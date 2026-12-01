// Licensed to the Apache Software Foundation (ASF) under one
// or more contributor license agreements.  See the NOTICE file
// distributed with this work for additional information
// regarding copyright ownership.  The ASF licenses this file
// to you under the Apache License, Version 2.0 (the
// "License"); you may not use this file except in compliance
// with the License.  You may obtain a copy of the License at
//
//   http://apache.org
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.

/**
 * AutoCompleteTextField support for Apache Click.
 * Depends on /click/control.js (window.Click namespace).
 */

(() => {
    'use strict';

    window.Click = window.Click || {};

    const parseOptions = (raw) => {
        const opts = {minChars: 1, frequency: 0.4};
        if (!raw)
            return opts;
        raw.split(',').forEach((pair) => {
            const [k, v] = pair.split(':').map((s) => s.trim());
            if (k && v !== undefined) {
                const num = Number(v);
                opts[k] = Number.isNaN(num) ? v.replace(/^['"]|['"]$/g, '') : num;
            }
        });
        return opts;
    };

    const initAutoComplete = (input) => {
        if (input.dataset.clickAcBound === 'true')
            return;
        input.dataset.clickAcBound = 'true';

        const container = document.getElementById(`${input.id}-auto-complete-div`);
        if (!container)
            return;

        const url = input.dataset.clickAcUrl || window.location.pathname;
        const extraParams = input.dataset.clickAcParams || '';
        const options = parseOptions(input.dataset.clickAcOptions);
        const delayMs = Math.max(0, (options.frequency || 0.4) * 1000);

        let timer = null;
        let controller = null;
        let activeIndex = -1;

        container.style.display = 'none';
        input.setAttribute('autocomplete', 'off');

        const hide = () => {
            container.style.display = 'none';
            container.innerHTML = '';
            activeIndex = -1;
        };

        const selectItem = (li) => {
            if (!li)
                return;
            input.value = li.textContent.trim();
            hide();
            input.dispatchEvent(new Event('change', {bubbles: true}));
        };

        const updateHighlight = (items) => {
            items.forEach((li, idx) => {
                li.classList.toggle('selected', idx === activeIndex);
            });
        };

        const fetchSuggestions = () => {
            const term = input.value;
            if (term.length < (options.minChars || 1)) {
                hide();
                return;
            }

            if (controller)
                controller.abort();
            controller = new AbortController();

            const body = new URLSearchParams(extraParams);
            body.set(input.id, '1');
            body.set(input.name, term);

            fetch(url, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8',
                    'X-Requested-With': 'XMLHttpRequest'
                },
                body: body.toString(),
                signal: controller.signal
            })
            .then((response) => (response.ok ? response.text() : null))
            .then((html) => {
                if (!html)
                    return;
                container.innerHTML = html;

                const items = Array.from(container.querySelectorAll('li'));
                if (items.length === 0) {
                    hide();
                    return;
                }

                activeIndex = -1;
                container.style.display = 'block';

                items.forEach((li) => {
                    li.addEventListener('mousedown', (e) => {
                        e.preventDefault();
                        selectItem(li);
                    });
                });
            })
            .catch((err) => {
                if (err.name !== 'AbortError') {
                    hide();
                }
            });
        };

        input.addEventListener('input', () => {
            clearTimeout(timer);
            timer = setTimeout(fetchSuggestions, delayMs);
        });

        input.addEventListener('keydown', (e) => {
            if (container.style.display === 'none')
                return;
            const items = Array.from(container.querySelectorAll('li'));
            if (items.length === 0)
                return;

            if (e.key === 'ArrowDown') {
                e.preventDefault();
                activeIndex = (activeIndex + 1) % items.length;
                updateHighlight(items);
            } else if (e.key === 'ArrowUp') {
                e.preventDefault();
                activeIndex = (activeIndex - 1 + items.length) % items.length;
                updateHighlight(items);
            } else if (e.key === 'Enter' && activeIndex >= 0) {
                e.preventDefault();
                selectItem(items[activeIndex]);
            } else if (e.key === 'Escape') {
                hide();
            }
        });

        input.addEventListener('blur', () => {
            setTimeout(hide, 150);
        });
    };

    const scan = (root = document) => {
        root.querySelectorAll('input[data-click-control="autocomplete"]').forEach(initAutoComplete);
    };

    window.Click.initAutoComplete = initAutoComplete;

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => scan());
    } else {
        scan();
    }
})();
