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

(() => {
    'use strict';
    window.Click = window.Click || {};

    /**
     * DomReady state and event queue.
     */
    Click.domready = Click.domready || {
        events: [],
        ready: document.readyState !== 'loading',
        run() {
            Click.domready.ready = true;
            let fn;
            while ((fn = Click.domready.events.shift())) {
                fn();
            }
        }
    };

    if (!Click.domready.ready) {
        document.addEventListener('DOMContentLoaded', Click.domready.run, {once: true});
        window.addEventListener('load', Click.domready.run, {once: true});
    }

    Click.addLoadEvent = (func) => {
        if (Click.domready.ready) {
            return func();
        }
        Click.domready.events.push(func);
    };

    window.addLoadEvent = Click.addLoadEvent;

    /* Keypress Filters */

    const getKeyCode = (event) => event.which || event.keyCode || 0;

    const isControlKey = (event, keyCode) =>
        event.ctrlKey || event.metaKey || event.altKey || keyCode < 32;

    window.doubleFilter = (event) => {
        const keyCode = getKeyCode(event);
        if (isControlKey(event, keyCode))
            return true;
        if ((keyCode >= 33 && keyCode <= 43) || keyCode === 47 || (keyCode >= 58 && keyCode <= 126)) {
            return false;
        }
        return true;
    };

    window.integerFilter = (event) => {
        const keyCode = getKeyCode(event);
        if (isControlKey(event, keyCode))
            return true;
        if ((keyCode >= 33 && keyCode <= 44) || (keyCode >= 46 && keyCode <= 47) || (keyCode >= 58 && keyCode <= 126)) {
            return false;
        }
        return true;
    };

    window.noLetterFilter = (event) => {
        const keyCode = getKeyCode(event);
        if (isControlKey(event, keyCode))
            return true;
        if ((keyCode >= 33 && keyCode <= 39) || keyCode === 47 || (keyCode >= 58 && keyCode <= 126)) {
            return false;
        }
        return true;
    };

    /* DOM & Class Helpers */

    window.setFocus = (id) => {
        const field = document.getElementById(id);
        if (field && typeof field.focus === 'function' && field.type !== 'hidden' && !field.disabled) {
            try {
                field.focus();
            } catch (_) {
                // Ignore focus errors on hidden/detached elements
            }
        }
    };

    window.trim = (str) => (str == null ? '' : String(str).trim());

    Click.hasClass = (element, cls) => Boolean(element && element.classList.contains(cls));

    Click.addClass = (element, cls) => {
        if (element && cls) {
            element.classList.add(cls);
        }
    };

    Click.removeClass = (element, cls) => {
        if (element && cls) {
            element.classList.remove(cls);
        }
    };

    Click.setFieldValidClass = (field) => {
        Click.removeClass(field, 'error');
    };

    Click.setFieldErrorClass = (field) => {
        Click.addClass(field, 'error');
    };

    /* Validation Functions */

    window.validateTextField = (id, required, minLength, maxLength, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }

        const value = field.value.trim();
        if (required && value.length === 0) {
            Click.setFieldErrorClass(field);
            return msgs[0];
        }
        if (required && minLength > 0 && value.length < minLength) {
            Click.setFieldErrorClass(field);
            return msgs[1];
        }
        if (maxLength > 0 && value.length > maxLength) {
            Click.setFieldErrorClass(field);
            return msgs[2];
        }

        Click.setFieldValidClass(field);
        return null;
    };

    window.validateCheckbox = (id, required, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }
        if (required && !field.checked) {
            return msgs[0];
        }
        return null;
    };

    window.validateSelect = (id, defaultValue, required, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }
        if (required) {
            if (field.value !== defaultValue) {
                Click.setFieldValidClass(field);
                return null;
            }
            Click.setFieldErrorClass(field);
            return msgs[0];
        }
        return null;
    };

    window.validateRadioGroup = (radioName, formId, required, msgs) => {
        if (!required)
            return null;
        const form = document.getElementById(formId);
        if (form) {
            const radios = form[radioName];
            if (!radios)
                return msgs[0];
            if (radios.checked)
                return null;
            for (let i = 0; i < radios.length; i++) {
                if (radios[i].checked) {
                    return null;
                }
            }
            return msgs[0];
        }
        return null;
    };

    window.validateFileField = (id, required, msgs) => {
        const field = document.getElementById(id);
        if (!field) {
            return `Field ${id} not found.`;
        }
        if (required && field.value.trim().length === 0) {
            Click.setFieldErrorClass(field);
            return msgs[0];
        }
        return null;
    };

    window.validateForm = (msgs, id, align, style) => {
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
                        + `<a class="error" href="javascript:setFocus('${fieldId}');">${fieldMsg}</a>`
                        + `</td></tr>`;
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

    /**
     * Submit the form and check that no field or button is named 'submit'.
     */
    Click.submit = (form) => {
        if (typeof form === 'undefined') {
            alert('Error: form is undefined. Usage: Click.submit(form)');
            return false;
        }

        if (form) {
            for (const el of form.elements) {
                if (el.name === 'submit') {
                    alert('Error: In order to submit the Form through JavaScript, buttons and fields must not be named "submit". Please rename the button/field called "submit".');
                    return false;
                }
            }
        }
        form.submit();
        return true;
    };

    /**
     * CLK-60 CLK-61
     * Submits table column inputs asynchronously via AJAX and replaces the
     * targeted table element while preserving the user's input focus caret.
     */
    Click.filterTableAjax = (inputElement, tableName, filterLinkName) => {
        const form = inputElement && inputElement.form;
        if (!form) return;

        const url = form.action || window.location.href;
        const params = new URLSearchParams(new FormData(form));
        params.append('actionLink', filterLinkName);
        params.append(filterLinkName, '1');

        fetch(url, {
            method: form.method || 'POST',
            headers: {
                'X-Requested-With': 'XMLHttpRequest',
                'Content-Type': 'application/x-www-form-urlencoded; charset=UTF-8'
            },
            body: params.toString()
        })
        .then((response) => {
            if (!response.ok) {
                throw new Error(`Table filter AJAX failed: ${response.status}`);
            }
            return response.text();
        })
        .then((html) => {
            const tempDiv = document.createElement('div');
            tempDiv.innerHTML = html;

            const oldTable = document.getElementById(tableName);
            const escapedId = CSS.escape ? CSS.escape(tableName) : tableName.replace(/"/g, '\\"');
            const newTable = tempDiv.querySelector(`table#${escapedId}`);

            if (oldTable && newTable) {
                const activeInputName = inputElement.name;
                const { selectionStart, selectionEnd } = inputElement;

                oldTable.parentNode.replaceChild(newTable, oldTable);

                const refreshedInputs = document.getElementsByName(activeInputName);
                if (refreshedInputs && refreshedInputs.length > 0) {
                    const refreshedInput = refreshedInputs;
                    refreshedInput.focus();
                    if (typeof selectionStart === 'number' && typeof selectionEnd === 'number') {
                        refreshedInput.setSelectionRange(selectionStart, selectionEnd);
                    }
                }
            }
        })
        .catch((err) => {
            console.error(err);
        });
    };
})();