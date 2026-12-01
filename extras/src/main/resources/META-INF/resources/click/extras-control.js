// Licensed to the Apache Software Foundation (ASF) under one
// or more contributor license agreements.  See the NOTICE file
// distributed with this work for additional information
// regarding copyright ownership.  The ASF licenses this file
// to you under the Apache License, Version 2.0 (the
// "License"); you may not use this file except in compliance
// with the License.  You may obtain a copy of the License at
//
//   http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.

/*
 * This file depends upon /click/control.js functions.
 */
(() => {
    'use strict';
    window.Click = window.Click || {};

    const isLetterOrDigit = (c) => /^[a-zA-Z0-9]$/.test(c);

    /* Validate Functions */

    window.validateCreditCardField = (id, typeId, required, minLength, maxLength, msgs) => {
        const msg = validateTextField(id, required, minLength, maxLength, msgs);
        if (msg) {
            return msg;
        }

        const field = document.getElementById(id);
        const type = document.getElementById(typeId).value;
        const value = field.value.replace(/[= ]/g, '');

        if (value.length > 0) {
            const length = value.length;
            if (length < 13) {
                Click.setFieldErrorClass(field);
                return msgs[3];
            }

            const firstDig = value.charAt(0);
            const secondDig = value.charAt(1);
            let isValid = false;

            if (type === 'VISA') {
                isValid = (length === 16 || length === 13) && firstDig === '4';
            } else if (type === 'MASTER') {
                isValid = length === 16 && firstDig === '5' && '12345'.includes(secondDig);
            } else if (type === 'AMEX') {
                isValid = length === 15 && firstDig === '3' && '47'.includes(secondDig);
            } else if (type === 'DINERS') {
                isValid = length === 14 && firstDig === '3' && '068'.includes(secondDig);
            } else if (type === 'DISCOVER') {
                isValid = length === 16 && value.startsWith('6011');
            }

            if (!isValid) {
                Click.setFieldErrorClass(field);
                return msgs[3];
            }
        }

        Click.setFieldValidClass(field);
        return null;
    };

    window.validateEmailField = (id, required, minLength, maxLength, msgs) => {
        const msg = validateTextField(id, required, minLength, maxLength, msgs);
        if (msg) {
            return msg;
        }

        const field = document.getElementById(id);
        const value = field.value;
        const length = value.length;

        if (length > 0) {
            const index = value.indexOf('@');
            if (index < 1 || index === length - 1) {
                Click.setFieldErrorClass(field);
                return msgs[3];
            }
            if (!isLetterOrDigit(value.charAt(0)) || !isLetterOrDigit(value.charAt(length - 1))) {
                Click.setFieldErrorClass(field);
                return msgs[3];
            }
        }

        Click.setFieldValidClass(field);
        return null;
    };

    window.validateNumberField = (id, required, minValue, maxValue, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }

        const value = field.value;
        if (value.length === 0) {
            if (required) {
                Click.setFieldErrorClass(field);
                return msgs[0];
            }
        } else {
            const num = Number(value);
            if (num > maxValue) {
                Click.setFieldErrorClass(field);
                return msgs[2];
            }
            if (num < minValue) {
                Click.setFieldErrorClass(field);
                return msgs[1];
            }
        }

        Click.setFieldValidClass(field);
        return null;
    };

    window.validatePickList = (id, required, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }

        if (field.options.length === 0 && required) {
            Click.setFieldErrorClass(field);
            return msgs[0];
        }

        Click.setFieldValidClass(field);
        return null;
    };

    window.validateRegexField = (id, required, minLength, maxLength, regex, msgs) => {
        const msg = validateTextField(id, required, minLength, maxLength, msgs);
        if (msg) {
            return msg;
        }

        const field = document.getElementById(id);
        if (field.value.length === 0 || new RegExp(regex).test(field.value)) {
            Click.setFieldValidClass(field);
            return null;
        }

        Click.setFieldErrorClass(field);
        return msgs[3];
    };

    /* PickList Functions */

    const pickListMoveItem = (from, to, values, hidden, isSelected) => {
        for (const option of hidden.options) {
            if (values.has(option.value)) {
                option.selected = isSelected;
            }
        }

        for (let i = from.options.length - 1; i >= 0; i--) {
            if (values.has(from.options[i].value)) {
                from.remove(i);
            }
        }

        to.options.length = 0;
        for (const option of hidden.options) {
            if (option.selected === isSelected) {
                to.add(new Option(option.text, option.value));
            }
        }
    };

    window.pickListMove = (from, to, hidden, isSelected) => {
        const values = new Set(
                Array.from(from.options)
                .filter((opt) => opt.selected)
                .map((opt) => opt.value)
                );
        pickListMoveItem(from, to, values, hidden, isSelected);
    };

    window.pickListMoveAll = (from, to, hidden, isSelected) => {
        const values = new Set(Array.from(from.options).map((opt) => opt.value));
        pickListMoveItem(from, to, values, hidden, isSelected);
    };

    /* Click Namespace Utilities */

    Click.getUrlParams = (url) => {
        if (!url || url === 'undefined') {
            return null;
        }
        const start = url.indexOf('?');
        if (start === -1) {
            return null;
        }
        const searchParams = new URLSearchParams(url.slice(start + 1));
        const params = [];
        for (const [name, value] of searchParams.entries()) {
            params.push({name, value});
        }
        return params;
    };

    Click.submitLinkAction = (link, formId) => {
        const params = Click.getUrlParams(link.href);
        if (!params) {
            return false;
        }
        const form = document.getElementById(formId);
        if (!form) {
            return false;
        }
        for (const param of params) {
            const input = document.createElement('input');
            input.type = 'hidden';
            input.name = param.name;
            input.value = param.value;
            form.appendChild(input);
        }
        form.submit();
        return false;
    };

    Click.getTabSheetNumber = (id) => {
        const node = document.getElementById(id);
        if (!node)
            return 1;
        const sheet = node.closest('[id^="tab-sheet-"]');
        return sheet ? sheet.id.slice(10) : 1;
    };

    Click.isTabSheet = (node) => {
        if (!node)
            return false;
        const id = node.getAttribute('id');
        return Boolean(id && id.includes('tab-sheet-'));
    };

    Click.validateTabbedForm = (msgs, id, align, style) => {
        let errorsHtml = '';
        let focusFieldId = null;

        for (const value of msgs) {
            if (value != null) {
                const index = value.lastIndexOf('|');
                const fieldMsg = value.slice(0, index);
                const fieldId = value.slice(index + 1);

                if (focusFieldId === null) {
                    focusFieldId = fieldId;
                }

                const styleAttr = style != null ? `" style="${style}` : '';
                errorsHtml += `<tr class="errors"><td class="errors" align="${align}${styleAttr}">`
                        + `<a class="error" href="javascript:onShowTab(Click.getTabSheetNumber('${fieldId}'));setFocus('${fieldId}');">`
                        + `${fieldMsg}</a></td></tr>`;
            }
        }

        if (errorsHtml.length > 0) {
            document.getElementById(`${id}-errorsDiv`).innerHTML = `<table class="errors">${errorsHtml}</table>`;
            document.getElementById(`${id}-errorsTr`).style.display = 'inline';
            setFocus(focusFieldId);
            return false;
        }

        return true;
    };
})();
