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
 * Expand/collapse functionality for the Click Tree control.
 */
(() => {
    'use strict';

    const expansionArray = ['expanded', 'collapsed'];
    const visibilityArray = ['show', 'hide'];
    const leafString = 'leaf';
    const lastNodeString = 'LastNode';

    window.addClass = (object, clazz) => {
        if (object && clazz) {
            object.classList.add(clazz);
        }
    };

    window.removeClass = (object, clazz) => {
        if (object && clazz) {
            object.classList.remove(clazz);
        }
    };

    window.classExists = (object, clazz) =>
        Boolean(object && clazz && object.classList.contains(clazz));

    window.removeString = (str1, str2) => {
        const index = str1.indexOf(str2);
        return index >= 0 ? str1.slice(0, index) : str1;
    };

    window.stopPropagation = (event) => {
        if (event && typeof event.stopPropagation === 'function') {
            event.stopPropagation();
        }
    };

    window.isClassExpanded = (object) =>
        Boolean(object && !object.className.includes(expansionArray[1]));

    window.isLeaf = (objectArg) =>
        Boolean(objectArg && objectArg.className.includes(leafString));

    window.handleIcons = (iconId, newClassName) => {
        const span = document.getElementById(iconId);
        if (!span || window.isLeaf(span)) {
            return;
        }
        span.className = `${newClassName}Icon`;
    };

    window.handleChildMenuIfExists = (objectArg, newIndex) => {
        const childMenu = objectArg.querySelector('ul');
        if (!childMenu) {
            return;
        }
        childMenu.classList.remove(visibilityArray[newIndex]);
        childMenu.classList.add(visibilityArray[1 - newIndex]);
    };

    window.handleNodeExpansion = (objectArg, event, expandId, iconId) => {
        window.stopPropagation(event);

        const span = document.getElementById(expandId);
        if (!span || window.isLeaf(span)) {
            return;
        }

        const index = window.isClassExpanded(span) ? 0 : 1;
        let newClassName = expansionArray[1 - index];
        let oldClassName = expansionArray[index];

        window.handleIcons(iconId, newClassName);

        if (span.className.indexOf(lastNodeString) > 0) {
            newClassName += lastNodeString;
            oldClassName += lastNodeString;
        }

        span.classList.remove(oldClassName);
        span.classList.add(newClassName);
        window.handleChildMenuIfExists(span, index);
    };
})();
