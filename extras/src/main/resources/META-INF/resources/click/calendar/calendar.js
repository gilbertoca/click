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
 * Vanilla ES6+ Calendar popup for Apache Click DateField.
 * Depends on /click/control.js (window.Click namespace) and /click/calendar/{style}.css.
 */
(() => {
    'use strict';
    window.Click = window.Click || {};

    Date.months = Date.months || [
        'January', 'February', 'March', 'April', 'May', 'June',
        'July', 'August', 'September', 'October', 'November', 'December'
    ];
    Date.monthAbbreviations = Date.monthAbbreviations || [
        'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
        'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'
    ];
    Date.dayNames = Date.dayNames || [
        'Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'
    ];
    Date.dayAbbreviations = Date.dayAbbreviations || [
        'Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'
    ];
    Date.weekdays = Date.weekdays || ['S', 'M', 'T', 'W', 'T', 'F', 'S'];
    if (typeof Date.first_day_of_week !== 'number') {
        Date.first_day_of_week = 0;
    }

    window._translations = window._translations || {
        OK: 'OK',
        Now: 'Now',
        Today: 'Today',
        Clear: 'Clear'
    };

    const pad2 = (n) => (n < 10 ? '0' + n : String(n));

    const parseDateWithPattern = (val, pattern) => {
        if (!val || !pattern)
            return null;
        let iVal = 0;
        let iPat = 0;
        const now = new Date();
        let year = now.getFullYear();
        let month = 1;
        let day = 1;
        let hh = 0;
        let mm = 0;
        let ss = 0;
        let ampm = '';

        const readInt = (minLen, maxLen) => {
            for (let len = maxLen; len >= minLen; len--) {
                const sub = val.slice(iVal, iVal + len);
                if (sub.length === len && /^\d+$/.test(sub)) {
                    iVal += len;
                    return parseInt(sub, 10);
                }
            }
            return null;
        };

        while (iPat < pattern.length) {
            const c = pattern.charAt(iPat);
            let token = '';
            while (iPat < pattern.length && pattern.charAt(iPat) === c) {
                token += pattern.charAt(iPat++);
            }

            if (token === 'yyyy' || token === 'yy' || token === 'y') {
                const minL = token === 'yyyy' ? 4 : 2;
                const maxL = token === 'yy' ? 2 : 4;
                const startIdx = iVal;
                const y = readInt(minL, maxL);
                if (y === null)
                    return null;
                year = (iVal - startIdx === 2) ? (y > 70 ? 1900 + y : 2000 + y) : y;
            } else if (token === 'MMM' || token === 'NNN') {
                const names = token === 'MMM'
                        ? Date.months.concat(Date.monthAbbreviations)
                        : Date.monthAbbreviations;
                let matched = 0;
                for (let i = 0; i < names.length; i++) {
                    const name = names[i];
                    if (val.slice(iVal, iVal + name.length).toLowerCase() === name.toLowerCase()) {
                        matched = (i % 12) + 1;
                        iVal += name.length;
                        break;
                    }
                }
                if (matched < 1 || matched > 12)
                    return null;
                month = matched;
            } else if (token === 'EE' || token === 'E') {
                const names = token === 'EE' ? Date.dayNames : Date.dayAbbreviations;
                for (const name of names) {
                    if (val.slice(iVal, iVal + name.length).toLowerCase() === name.toLowerCase()) {
                        iVal += name.length;
                        break;
                    }
                }
            } else if (token === 'MM' || token === 'M') {
                const m = readInt(token.length, 2);
                if (m === null || m < 1 || m > 12)
                    return null;
                month = m;
            } else if (token === 'dd' || token === 'd') {
                const d = readInt(token.length, 2);
                if (d === null || d < 1 || d > 31)
                    return null;
                day = d;
            } else if (token === 'hh' || token === 'h') {
                const h = readInt(token.length, 2);
                if (h === null || h < 1 || h > 12)
                    return null;
                hh = h;
            } else if (token === 'HH' || token === 'H') {
                const h = readInt(token.length, 2);
                if (h === null || h < 0 || h > 23)
                    return null;
                hh = h;
            } else if (token === 'mm' || token === 'm') {
                const m = readInt(token.length, 2);
                if (m === null || m < 0 || m > 59)
                    return null;
                mm = m;
            } else if (token === 'ss' || token === 's') {
                const s = readInt(token.length, 2);
                if (s === null || s < 0 || s > 59)
                    return null;
                ss = s;
            } else if (token === 'a') {
                const sub = val.slice(iVal, iVal + 2).toUpperCase();
                if (sub !== 'AM' && sub !== 'PM')
                    return null;
                ampm = sub;
                iVal += 2;
            } else {
                if (val.slice(iVal, iVal + token.length) !== token)
                    return null;
                iVal += token.length;
            }
        }

        if (iVal !== val.length)
            return null;
        if (hh < 12 && ampm === 'PM')
            hh += 12;
        else if (hh > 11 && ampm === 'AM')
            hh -= 12;

        const parsed = new Date(year, month - 1, day, hh, mm, ss);
        return parsed.getMonth() === month - 1 ? parsed : null;
    };

    const formatDateWithPattern = (date, pattern) => {
        const y = String(date.getFullYear());
        const M = date.getMonth() + 1;
        const d = date.getDate();
        const E = date.getDay();
        const H = date.getHours();
        const m = date.getMinutes();
        const s = date.getSeconds();
        const h = H === 0 ? 12 : (H > 12 ? H - 12 : H);

        const map = {
            y: y,
            yyyy: y,
            yy: y.slice(-2),
            M: String(M),
            MM: pad2(M),
            MMM: Date.months[M - 1],
            NNN: Date.monthAbbreviations[M - 1],
            d: String(d),
            dd: pad2(d),
            E: Date.dayAbbreviations[E],
            EE: Date.dayNames[E],
            H: String(H),
            HH: pad2(H),
            h: String(h),
            hh: pad2(h),
            a: H > 11 ? 'PM' : 'AM',
            m: String(m),
            mm: pad2(m),
            s: String(s),
            ss: pad2(s)
        };

        let result = '';
        let i = 0;
        while (i < pattern.length) {
            const c = pattern.charAt(i);
            let token = '';
            while (i < pattern.length && pattern.charAt(i) === c) {
                token += pattern.charAt(i++);
            }
            result += map[token] !== undefined ? map[token] : token;
        }
        return result;
    };

    class ClickCalendar {
        constructor(input, options = {}) {
            this.input = typeof input === 'string' ? document.getElementById(input) : input;
            if (!this.input)
                return;

            if (this.input._clickCalendar) {
                this.input._clickCalendar.close();
            }
            this.input._clickCalendar = this;

            const yearRange = Array.isArray(options.year_range) ? options.year_range : Array.of(1930, 2050);

            this.options = {
                formatValue: options.formatValue || 'dd MMM yyyy',
                time: options.time || false,
                buttons: Boolean(options.buttons),
                minuteInterval: options.minute_interval || 1,
                popupBy: typeof options.popup_by === 'string'
                        ? document.getElementById(options.popup_by)
                        : (options.popup_by || this.input),
                minYear: yearRange[0],
                maxYear: yearRange[1]
            };

            const existing = parseDateWithPattern(this.input.value.trim(), this.options.formatValue);
            this.selectionMade = Boolean(existing);
            this.selectedDate = existing || new Date();
            if (!existing) {
                this.selectedDate.setHours(12, 0, 0, 0);
            }
            this.viewDate = new Date(this.selectedDate.getFullYear(), this.selectedDate.getMonth(), 1);

            this.buildDOM();
            this.refresh();
            this.position();

            this.onDocMouseDown = (e) => {
                if (!this.root.contains(e.target) && e.target !== this.options.popupBy) {
                    this.close();
                }
            };
            this.onDocKeyDown = (e) => {
                if (e.key === 'Escape') {
                    this.close();
                }
            };
            document.addEventListener('mousedown', this.onDocMouseDown);
            document.addEventListener('keydown', this.onDocKeyDown);
        }

        buildDOM() {
            this.root = document.createElement('div');
            this.root.className = 'calendar_date_select';
            Object.assign(this.root.style, {
                position: 'absolute',
                visibility: 'hidden',
                left: '0px',
                top: '0px'
            });
            // Header
            const header = document.createElement('div');
            header.className = 'cds_header';
            const prevBtn = document.createElement('a');
            prevBtn.href = '#';
            prevBtn.className = 'prev';
            prevBtn.textContent = '<';
            prevBtn.addEventListener('click', (e) => {
                e.preventDefault();
                this.navMonth(-1);
            });
            const nextBtn = document.createElement('a');
            nextBtn.href = '#';
            nextBtn.className = 'next';
            nextBtn.textContent = '>';
            nextBtn.addEventListener('click', (e) => {
                e.preventDefault();
                this.navMonth(1);
            });
            this.monthSelect = document.createElement('select');
            this.monthSelect.className = 'month';
            Date.months.forEach((name, idx) => {
                this.monthSelect.add(new Option(name, String(idx)));
            });
            this.monthSelect.addEventListener('change', () => {
                this.viewDate.setMonth(Number(this.monthSelect.value));
                this.refresh();
            });
            this.yearSelect = document.createElement('select');
            this.yearSelect.className = 'year';
            for (let y = this.options.minYear; y <= this.options.maxYear; y++) {
                this.yearSelect.add(new Option(String(y), String(y)));
            }
            this.yearSelect.addEventListener('change', () => {
                this.viewDate.setFullYear(Number(this.yearSelect.value));
                this.refresh();
            });
            header.append(prevBtn, nextBtn, this.monthSelect, this.yearSelect);
            this.root.appendChild(header);
            // Grid
            const body = document.createElement('div');
            body.className = 'cds_body';
            const table = document.createElement('table');
            table.cellPadding = '0';
            table.cellSpacing = '0';
            table.style.width = '100%';
            const thead = table.createTHead();
            const headRow = thead.insertRow();
            Date.weekdays.forEach((wd) => {
                const th = document.createElement('th');
                th.textContent = wd;
                headRow.appendChild(th);
            });
            const tbody = table.createTBody();
            this.cells = [];
            for (let idx = 0; idx < 42; idx++) {
                if (idx % 7 === 0) {
                    tbody.insertRow();
                }
                const row = tbody.rows[tbody.rows.length - 1];
                const td = row.insertCell();
                td.style.cursor = 'pointer';
                const weekday = (idx + Date.first_day_of_week) % 7;
                if (weekday === 0 || weekday === 6) {
                    td.classList.add('weekend');
                }
                const inner = document.createElement('div');
                td.appendChild(inner);
                td.addEventListener('click', () => this.selectDay(td._date));
                this.cells.push(td);
            }
            body.appendChild(table);
            this.root.appendChild(body);
            
            // Time & Buttons bar
            if (this.options.time || this.options.buttons) {
                const buttons = document.createElement('div');
                buttons.className = 'cds_buttons';
                if (this.options.time) {
                    const at = document.createElement('span');
                    at.className = 'at_sign';
                    at.textContent = '@ ';
                    buttons.appendChild(at);
                    this.hourSelect = document.createElement('select');
                    this.hourSelect.className = 'hour';
                    for (let h = 0; h < 24; h++) {
                        const ampm = h < 12 ? 'AM' : 'PM';
                        const h12 = h === 0 ? 12 : (h > 12 ? h - 12 : h);
                        this.hourSelect.add(new Option(h12 + ' ' + ampm, String(h)));
                    }
                    this.hourSelect.value = String(this.selectedDate.getHours());
                    this.hourSelect.addEventListener('change', () => {
                        this.selectedDate.setHours(Number(this.hourSelect.value));
                        if (this.selectionMade)
                            this.commitValue(false);
                    });
                    const sep = document.createElement('span');
                    sep.className = 'seperator';
                    sep.textContent = ':';
                    this.minuteSelect = document.createElement('select');
                    this.minuteSelect.className = 'minute';
                    for (let m = 0; m < 60; m += this.options.minuteInterval) {
                        this.minuteSelect.add(new Option(pad2(m), String(m)));
                    }
                    const currentMin = Math.floor(this.selectedDate.getMinutes() / this.options.minuteInterval) * this.options.minuteInterval;
                    this.minuteSelect.value = String(currentMin);
                    this.minuteSelect.addEventListener('change', () => {
                        this.selectedDate.setMinutes(Number(this.minuteSelect.value));
                        if (this.selectionMade)
                            this.commitValue(false);
                    });
                    buttons.append(this.hourSelect, sep, this.minuteSelect, document.createTextNode(' '));
                }
                if (this.options.buttons) {
                    const addActionLink = (label, handler) => {
                        const a = document.createElement('a');
                        a.href = '#';
                        a.textContent = label;
                        a.addEventListener('click', (e) => {
                            e.preventDefault();
                            handler();
                        });
                        buttons.appendChild(a);
                    };
                    const addSep = () => {
                        const s = document.createElement('span');
                        s.className = 'button_seperator';
                        s.textContent = ' | ';
                        buttons.appendChild(s);
                    };
                    addActionLink(window._translations.Today, () => {
                        const now = new Date();
                        this.selectDay(now, !this.options.time);
                    });
                    if (this.options.time) {
                        addSep();
                        addActionLink(window._translations.Now, () => {
                            const now = new Date();
                            this.selectedDate = now;
                            if (this.hourSelect)
                                this.hourSelect.value = String(now.getHours());
                            if (this.minuteSelect)
                                this.minuteSelect.value = String(now.getMinutes());
                            this.selectDay(now, false);
                        });
                        addSep();
                        addActionLink(window._translations.OK, () => {
                            if (!this.selectionMade)
                                this.selectDay(this.selectedDate, true);
                            else
                                this.close();
                        });
                    }
                    addSep();
                    addActionLink(window._translations.Clear, () => {
                        this.input.value = '';
                        this.input.dispatchEvent(new Event('change', {bubbles: true}));
                        this.close();
                    });
                }
                this.root.appendChild(buttons);
            }
            document.body.appendChild(this.root);
        }
        position() {
            const anchor = this.options.popupBy;
            const rect = anchor.getBoundingClientRect();
            const calHeight = this.root.offsetHeight;
            const spaceBelow = window.innerHeight - rect.bottom;
            const placeAbove = spaceBelow < calHeight && rect.top > calHeight;
            const left = rect.left + window.scrollX;
            const top = (placeAbove ? rect.top - calHeight : rect.bottom) + window.scrollY;
            this.root.style.left = left + 'px';
            this.root.style.top = top + 'px';
            this.root.style.visibility = '';
        }
        navMonth(delta) {
            const next = new Date(this.viewDate.getFullYear(), this.viewDate.getMonth() + delta, 1);
            if (next.getFullYear() < this.options.minYear || next.getFullYear() > this.options.maxYear) {
                return;
            }
            this.viewDate = next;
            this.refresh();
        }
        refresh() {
            const viewYear = this.viewDate.getFullYear();
            const viewMonth = this.viewDate.getMonth();
            this.monthSelect.value = String(viewMonth);
            this.yearSelect.value = String(viewYear);
            const firstOfMonth = new Date(viewYear, viewMonth, 1, 12, 0, 0);
            let preDays = firstOfMonth.getDay();
            if (preDays < 3)
                preDays += 7;
            const start = new Date(viewYear, viewMonth, 1 - preDays + Date.first_day_of_week, 12, 0, 0);
            const today = new Date();
            const isSameDay = (a, b) =>
                a.getFullYear() === b.getFullYear() &&
                        a.getMonth() === b.getMonth() &&
                        a.getDate() === b.getDate();
            for (let idx = 0; idx < 42; idx++) {
                const cellDate = new Date(start.getFullYear(), start.getMonth(), start.getDate() + idx, 12, 0, 0);
                const td = this.cells[idx];
                const div = td.firstElementChild;
                td._date = cellDate;
                div.textContent = String(cellDate.getDate());
                div.className = cellDate.getMonth() !== viewMonth ? 'other' : '';
                td.classList.toggle('today', isSameDay(cellDate, today));
                td.classList.toggle('selected', this.selectionMade && isSameDay(cellDate, this.selectedDate));
            }
        }
        selectDay(date, shouldClose = !this.options.time) {
            this.selectedDate.setFullYear(date.getFullYear(), date.getMonth(), date.getDate());
            this.viewDate = new Date(date.getFullYear(), date.getMonth(), 1);
            this.selectionMade = true;
            this.refresh();
            this.commitValue(shouldClose);
        }
        commitValue(shouldClose) {
            if (this.input.disabled || this.input.readOnly)
                return;
            const formatted = formatDateWithPattern(this.selectedDate, this.options.formatValue);
            const changed = this.input.value !== formatted;
            this.input.value = formatted;
            if (changed) {
                this.input.dispatchEvent(new Event('change', {bubbles: true}));
            }
            if (shouldClose) {
                this.close();
            }
        }
        close() {
            if (this.closed)
                return;
            this.closed = true;
            document.removeEventListener('mousedown', this.onDocMouseDown);
            document.removeEventListener('keydown', this.onDocKeyDown);
            if (this.input) {
                delete this.input._clickCalendar;
            }
            if (this.root && this.root.parentNode) {
                this.root.parentNode.removeChild(this.root);
            }
        }
    }
    // Backwards-compatible constructor name
    window.CalendarDateSelect = ClickCalendar;
    window.Click.Calendar = ClickCalendar;
    const initDateField = (button) => {
        if (button.dataset.clickCalBound === 'true')
            return;
        button.dataset.clickCalBound = 'true';
        button.addEventListener('click', () => {
            const targetId = button.dataset.clickTarget;
            const input = document.getElementById(targetId);
            if (!input)
                return;
            const showTime = button.dataset.clickShowTime === 'true';
            const minYear = Number(button.dataset.clickMinYear || 1930);
            const maxYear = Number(button.dataset.clickMaxYear || 2050);
            new ClickCalendar(input, {
                minute_interval: 1,
                popup_by: button,
                buttons: showTime,
                time: showTime ? 'mixed' : false,
                formatValue: button.dataset.clickFormat || 'dd MMM yyyy',
                year_range: [minYear, maxYear]
            });
        });
    };
    const scan = (root = document) => {
        root.querySelectorAll('img[data-click-control="datefield-button"]').forEach(initDateField);
    };
    window.Click.initDateField = initDateField;
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', () => scan());
    } else {
        scan();
    }
})();