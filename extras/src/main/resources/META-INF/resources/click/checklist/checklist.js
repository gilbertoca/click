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
 * CheckList support for Apache Click (hover/sortable drag-and-drop & validation).
 */
(() => {
    'use strict';

    window.Click = window.Click || {};

    const initSortableList = (ul) => {
        if (!ul || ul.dataset.clickSortableBound === 'true') {
            return;
        }
        ul.dataset.clickSortableBound = 'true';

        let draggedItem = null;

        Array.from(ul.children).forEach((li) => {
            if (li.tagName !== 'LI') {
                return;
            }
            li.draggable = true;

            li.addEventListener('dragstart', (e) => {
                draggedItem = li;
                li.classList.add('dragging');
                if (e.dataTransfer) {
                    e.dataTransfer.effectAllowed = 'move';
                    e.dataTransfer.setData('text/plain', '');
                }
            });

            li.addEventListener('dragover', (e) => {
                e.preventDefault();
                if (!draggedItem || draggedItem === li) {
                    return;
                }
                const rect = li.getBoundingClientRect();
                const insertAfter = (e.clientY - rect.top) > (rect.height / 2);
                ul.insertBefore(draggedItem, insertAfter ? li.nextSibling : li);
            });

            li.addEventListener('dragend', () => {
                li.classList.remove('dragging');
                draggedItem = null;
            });
        });
    };

    // Backwards-compatible global helper
    window.initChecklist = (checkListId) => {
        const ul = document.getElementById(checkListId);
        if (ul && ul.dataset.clickSortable === 'true') {
            initSortableList(ul);
        }
    };

    window.validateCheckList = (checkListName, formId, required, msgs) => {
        if (!required) {
            return null;
        }
        const form = document.getElementById(formId);
        if (!form) {
            return null;
        }

        const controls = form.elements[checkListName];
        if (!controls) {
            return msgs[0];
        }

        if (typeof controls.checked === 'boolean') {
            return controls.checked ? null : msgs[0];
        }

        for (let i = 0; i < controls.length; i++) {
            if (controls[i].checked) {
                return null;
            }
        }
        return msgs[0];
    };

    const scan = (root = document) => {
        root.querySelectorAll('ul[data-click-sortable="true"]').forEach(initSortableList);
    };

    window.Click.initChecklist = window.initChecklist;

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => scan());
    } else {
        scan();
    }
})();
