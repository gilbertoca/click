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
 * Cookie manipulation helpers for the Click Tree control.
 * Depends on /click/tree/tree.js.
 */
(() => {
    'use strict';
    window.getCookie = (name) => {
        if (!document.cookie) {
            return '';
        }
        const prefix = `${name}=`;
        const parts = document.cookie.split(';');
        for (const part of parts) {
            const trimmed = part.trim();
            if (trimmed.startsWith(prefix)) {
                return decodeURIComponent(trimmed.slice(prefix.length));
            }
        }
        return '';
    };

    window.setCookie = (name, value, expires, path, domain, secure) => {
        let cookieStr = `${name}=${encodeURIComponent(value)}`;
        if (expires) {
            const expireDate = new Date(Date.now() + expires * 86400000);
            cookieStr += `;expires=${expireDate.toUTCString()}`;
        }
        if (path) {
            cookieStr += `;path=${path}`;
        }
        if (domain) {
            cookieStr += `;domain=${domain}`;
        }
        if (secure) {
            cookieStr += ';secure';
        }
        document.cookie = cookieStr;
    };

    window.arrayContains = (ar, value) => ar.includes(String(value));

    window.removeValues = (ar, value) => {
        const target = String(value);
        for (let i = ar.length - 1; i >= 0; i--) {
            if (ar[i] === target) {
                ar.splice(i, 1);
            }
        }
        return ar;
    };

    window.addCookieValue = (expandedCookieName, value) => {
        let cookie = window.getCookie(expandedCookieName);
        let result = '';

        if (!cookie || cookie.startsWith('""')) {
            result = `"${value}"`;
        } else {
            cookie = cookie.replace(/"/g, '');
            const ar = cookie ? cookie.split(',') : [];
            if (window.arrayContains(ar, value)) {
                return false;
            }
            ar.push(String(value));
            result = `"${ar.join(',')}"`;
        }

        window.setCookie(expandedCookieName, result, 0, '/');
        return true;
    };

    window.removeCookieValue = (expandedCookieName, value) => {
        let cookie = window.getCookie(expandedCookieName);
        if (!cookie || cookie.startsWith('""')) {
            return false;
        }
        cookie = cookie.replace(/"/g, '');
        const ar = window.removeValues(cookie.split(','), value);
        const result = `"${ar.join(',')}"`;

        window.setCookie(expandedCookieName, result, 0, '/');
        return true;
    };

    window.handleCookie = (object, event, expandId, nodeId, expandedCookieName, collapsedCookieName) => {
        window.stopPropagation(event);
        const span = document.getElementById(expandId);

        if (window.isClassExpanded(span)) {
            window.addCookieValue(expandedCookieName, nodeId);
            window.removeCookieValue(collapsedCookieName, nodeId);
        } else {
            window.removeCookieValue(expandedCookieName, nodeId);
            window.addCookieValue(collapsedCookieName, nodeId);
        }
    };
})();
