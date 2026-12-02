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

/*
 * Select/deselect highlighting functionality for the Click CheckboxTree control.
 * Depends on /click/tree/tree.js.
 */
(() => {
    'use strict';

    const selectionArray = ['selected', 'unselected'];

    window.replaceOrAddClass = (object, class1, class2) => {
        if (!object) {
            return;
        }
        object.classList.remove(class1);
        object.classList.add(class2);
    };

    window.handleCheckboxSibling = (checkbox) => {
        const text = checkbox.nextElementSibling || checkbox.nextSibling;
        if (!text || text.nodeType !== Node.ELEMENT_NODE) {
            return;
        }
        if (checkbox.checked) {
            window.replaceOrAddClass(text, selectionArray[1], selectionArray[0]);
        } else {
            window.replaceOrAddClass(text, selectionArray[0], selectionArray[1]);
        }
    };

    window.handleCheckboxesSelection = (checkboxes, checked) => {
        for (let i = 0; i < checkboxes.length; i++) {
            const input = checkboxes[i];
            if (input.type === 'checkbox') {
                input.checked = checked;
                window.handleCheckboxSibling(input);
            }
        }
    };

    window.handleCheckboxSelection = (checkboxId, index, selectChildren) => {
        const checkbox = document.getElementById(checkboxId);
        if (!checkbox) {
            return;
        }
        const checked = index === 1;
        const elements = selectChildren
                ? checkbox.parentNode.querySelectorAll('input[type="checkbox"]')
                : [checkbox];
        window.handleCheckboxesSelection(elements, checked);
    };

    window.handleNodeSelection = (objectArg, event, selectId, checkboxId, selectChildren) => {
        window.stopPropagation(event);

        const span = document.getElementById(selectId);
        const index = span && span.classList.contains(selectionArray[1]) ? 1 : 0;
        window.handleCheckboxSelection(checkboxId, index, selectChildren);
    };

    window.onCheckboxClick = (checkbox, event, selectId, selectChildren) => {
        window.stopPropagation(event);

        const elements = selectChildren
                ? checkbox.parentNode.querySelectorAll('input[type="checkbox"]')
                : [checkbox];
        window.handleCheckboxesSelection(elements, checkbox.checked);
    };
})();
