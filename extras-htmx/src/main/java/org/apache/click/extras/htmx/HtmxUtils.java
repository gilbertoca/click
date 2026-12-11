/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.click.extras.htmx;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.click.ActionResult;
import org.apache.click.Behavior;
import org.apache.click.Context;
import org.apache.click.Control;
import org.apache.click.util.HtmlStringBuffer;

/**
 * Utility methods for working with htmx request/response headers and
 * Out-of-Band (OOB) HTML fragment swaps in Apache Click.
 */
public final class HtmxUtils {

    /**
     * The {@code HX-Request} header sent by htmx on AJAX requests.
     */
    public static final String HX_REQUEST = "HX-Request";

    /**
     * The {@code HX-Trigger} response header to trigger client-side events.
     */
    public static final String HX_TRIGGER = "HX-Trigger";

    /**
     * The {@code HX-Trigger-After-Settle} response header.
     */
    public static final String HX_TRIGGER_AFTER_SETTLE = "HX-Trigger-After-Settle";

    /**
     * The {@code HX-Trigger-After-Swap} response header.
     */
    public static final String HX_TRIGGER_AFTER_SWAP = "HX-Trigger-After-Swap";

    /**
     * The {@code HX-Redirect} response header for client-side redirects.
     */
    public static final String HX_REDIRECT = "HX-Redirect";

    /**
     * The {@code HX-Refresh} response header to trigger a full page reload.
     */
    public static final String HX_REFRESH = "HX-Refresh";

    /**
     * The {@code HX-Retarget} response header to override the target element.
     */
    public static final String HX_RETARGET = "HX-Retarget";

    /**
     * The {@code HX-Reswap} response header to override the swap strategy.
     */
    public static final String HX_RESWAP = "HX-Reswap";

    /**
     * The {@code HX-Push-Url} response header to push a URL into browser
     * history.
     */
    public static final String HX_PUSH_URL = "HX-Push-Url";

    private HtmxUtils() {
    }

    /**
     * Returns {@code true} if the current request was initiated by htmx
     * ({@code HX-Request: true}).
     *
     * @param context the current Click request context
     * @return {@code true} if the request contains {@code HX-Request: true}
     */
    public static boolean isHtmxRequest(Context context) {
        if (context == null || context.getRequest() == null) {
            return false;
        }
        return isHtmxRequest(context.getRequest());
    }

    /**
     * Returns {@code true} if the given servlet request was initiated by htmx.
     *
     * @param request the HTTP servlet request
     * @return {@code true} if the request contains {@code HX-Request: true}
     */
    public static boolean isHtmxRequest(HttpServletRequest request) {
        return request != null && "true".equalsIgnoreCase(request.getHeader(HX_REQUEST));
    }

    /**
     * Sets the {@code HX-Trigger} response header to trigger client-side events
     * once the response is received.
     *
     * @param context the current Click request context
     * @param eventName the client-side event name or JSON payload
     */
    public static void trigger(Context context, String eventName) {
        setHeader(context, HX_TRIGGER, eventName);
    }

    /**
     * Sets the {@code HX-Redirect} response header to perform a client-side
     * redirect.
     *
     * @param context the current Click request context
     * @param url the target redirect URL
     */
    public static void redirect(Context context, String url) {
        setHeader(context, HX_REDIRECT, url);
    }

    /**
     * Sets {@code HX-Refresh: true} to trigger a full page reload on the
     * client.
     *
     * @param context the current Click request context
     */
    public static void refresh(Context context) {
        setHeader(context, HX_REFRESH, "true");
    }

    /**
     * Overrides the target element on the client via {@code HX-Retarget}.
     *
     * @param context the current Click request context
     * @param cssSelector the CSS selector of the new target element
     */
    public static void retarget(Context context, String cssSelector) {
        setHeader(context, HX_RETARGET, cssSelector);
    }

    /**
     * Overrides the swap strategy on the client via {@code HX-Reswap}.
     *
     * @param context the current Click request context
     * @param swapStrategy the htmx swap strategy (e.g. {@code outerHTML},
     * {@code innerHTML})
     */
    public static void reswap(Context context, String swapStrategy) {
        setHeader(context, HX_RESWAP, swapStrategy);
    }

    /**
     * Pushes a new URL into the browser history stack via {@code HX-Push-Url}.
     *
     * @param context the current Click request context
     * @param url the URL to push into the browser history
     */
    public static void pushUrl(Context context, String url) {
        setHeader(context, HX_PUSH_URL, url);
    }

    /**
     * Renders a Click {@link Control} wrapped as an Out-of-Band swap fragment
     * ({@code <div id="<controlId>" hx-swap-oob="true">...</div>}) so htmx
     * updates it anywhere on the page alongside the primary target.
     *
     * @param control the Click control to render as an Out-of-Band fragment
     * @return the Out-of-Band HTML fragment string
     */
    public static String oobControl(Control control) {
        if (control == null) {
            throw new IllegalArgumentException("Control cannot be null");
        }
        String id = control.getId();
        if (id == null || id.isBlank()) {
            id = control.getName();
        }
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Control must have an 'id' or 'name' for OOB swap");
        }

        // Ensures that HtmxBehavior (or other Behaviors) set the attributes
        // even during an AJAX response in which the normal page lifecycle was skipped.
        if (control.hasBehaviors()) {
            for (Behavior behavior : control.getBehaviors()) {
                behavior.preResponse(control);
            }
        }

        String rendered = control.toString();
        if (rendered.contains("id=\"" + id + "\"")) {
            return rendered.replaceFirst("id=\"" + id + "\"", "id=\"" + id + "\" hx-swap-oob=\"outerHTML\"");
        }
        return oobHtml(id, rendered);
    }

    /**
     * Wraps raw HTML content in an Out-of-Band swap container targeting
     * {@code targetId}.
     *
     * @param targetId the HTML element {@code id} to swap out-of-band
     * @param htmlContent the inner HTML content for the target element
     * @return the Out-of-Band HTML fragment string
     */
    public static String oobHtml(String targetId, String htmlContent) {
        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("targetId cannot be null or blank");
        }
        HtmlStringBuffer buffer = new HtmlStringBuffer(htmlContent != null ? htmlContent.length() + 72 : 72);
        buffer.append("<div id=\"").appendEscaped(targetId).append("\" hx-swap-oob=\"innerHTML\">");
        if (htmlContent != null) {
            buffer.append(htmlContent);
        }
        buffer.append("</div>");
        return buffer.toString();
    }

    /**
     * Combines a primary HTML response fragment with one or more Out-of-Band
     * HTML fragments into a single {@link ActionResult}.
     *
     * @param primaryHtml the primary HTML content returned to the main target
     * @param oobFragments optional Out-of-Band HTML fragments
     * @return an HTML {@link ActionResult} containing the combined fragments
     */
    public static ActionResult combine(String primaryHtml, String... oobFragments) {
        HtmlStringBuffer buffer = new HtmlStringBuffer(256);
        if (primaryHtml != null) {
            buffer.append(primaryHtml);
        }
        if (oobFragments != null) {
            for (String fragment : oobFragments) {
                if (fragment != null && !fragment.isBlank()) {
                    buffer.append("\n").append(fragment);
                }
            }
        }
        return new ActionResult(buffer.toString(), ActionResult.HTML);
    }

    private static void setHeader(Context context, String name, String value) {
        if (context == null || context.getResponse() == null) {
            throw new IllegalStateException("Context or HttpServletResponse is not available");
        }
        HttpServletResponse response = context.getResponse();
        response.setHeader(name, value);
    }
}
