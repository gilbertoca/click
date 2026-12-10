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

import java.util.List;
import org.apache.click.Control;
import org.apache.click.ajax.DefaultAjaxBehavior;
import org.apache.click.control.AbstractControl;
import org.apache.click.control.AbstractLink;
import org.apache.click.control.Button;
import org.apache.click.control.Field;
import org.apache.click.control.Form;
import org.apache.click.element.Element;
import org.apache.click.element.JsImport;
import org.apache.click.util.ClickUtils;

/**
 * Provides declarative htmx (HTML over the wire) integration for Click
 * controls.
 * <p>
 * Automatically imports {@code htmx.min.js} and configures
 * {@code hx-get}/{@code hx-post}, {@code hx-headers}
 * ({@code X-Requested-With: XMLHttpRequest}), and {@code hx-vals}
 * ({@code {"<controlId>": "1"}}) so Click's {@code ControlRegistry} dispatches
 * {@link #onAction(Control)} seamlessly.
 */
public class HtmxBehavior extends DefaultAjaxBehavior {

    private static final long serialVersionUID = 1L;

    /**
     * Default bundled htmx script path under META-INF/resources.
     */
    public static final String HTMX_JS_PATH = "/click/htmx/htmx-2.0.11.min.js";

    private String target;
    private String swap;
    private String trigger;
    private String indicator;
    private String pushUrl;
    private String confirm;
    private boolean includeJs = true;

    public HtmxBehavior() {
    }

    public HtmxBehavior(String target) {
        this.target = target;
    }

    public HtmxBehavior(String target, String swap) {
        this.target = target;
        this.swap = swap;
    }

    // --- Fluent Configuration ---
    public HtmxBehavior target(String target) {
        this.target = target;
        return this;
    }

    public HtmxBehavior swap(String swap) {
        this.swap = swap;
        return this;
    }

    public HtmxBehavior trigger(String trigger) {
        this.trigger = trigger;
        return this;
    }

    public HtmxBehavior indicator(String indicator) {
        this.indicator = indicator;
        return this;
    }

    public HtmxBehavior pushUrl(String pushUrl) {
        this.pushUrl = pushUrl;
        return this;
    }

    public HtmxBehavior confirm(String confirm) {
        this.confirm = confirm;
        return this;
    }

    /**
     * Controls whether this behavior automatically adds {@code htmx.min.js} to
     * the page head. Set to {@code false} if your layout template already loads
     * htmx globally.
     * @param includeJs
     * @return this
     */
    public HtmxBehavior includeJs(boolean includeJs) {
        this.includeJs = includeJs;
        return this;
    }

    // --- Lifecycle Hooks ---
    @Override
    public void preRenderHeadElements(Control source) {
        if (source instanceof AbstractControl control) {
            configureControlAttributes(control);
        }
        // Delegates to DefaultAjaxBehavior so addHeadElementsOnce runs once
        super.preRenderHeadElements(source);
    }

    @Override
    public void preResponse(Control source) {
        if (source instanceof AbstractControl control) {
            configureControlAttributes(control);
        }
    }

    @Override
    protected void addHeadElementsOnce(Control source) {
        if (!includeJs) {
            return;
        }
        List<Element> headElements = source.getHeadElements();
        String versionIndicator = ClickUtils.getApplicationResourceVersionIndicator();
        JsImport jsImport = new JsImport(HTMX_JS_PATH + versionIndicator);
        if (!headElements.contains(jsImport)) {
            headElements.add(jsImport);
        }
    }

    protected void configureControlAttributes(AbstractControl control) {
        String controlId = control.getId();
        if (controlId == null || controlId.isBlank()) {
            String controlName = control.getName();
            if (controlName != null && !controlName.isBlank()) {
                controlId = controlName;
                control.setId(controlId);
            } else {
                throw new IllegalStateException(
                        "Control [" + control.getClass().getName() + "] must have an 'id' or 'name' set when using HtmxBehavior.");
            }
        }

        // 1. Auto-configure hx-get / hx-post if no hx-<method> attribute is explicitly defined
        if (!hasExplicitHttpMethod(control)) {
            if (control instanceof AbstractLink link) {
                control.setAttribute("hx-get", link.getHref());
            } else if (control instanceof Form form) {
                control.setAttribute("hx-post", form.getActionURL());
            } else if (control instanceof Button || control instanceof Field) {
                Form parentForm = findParentForm(control);
                String actionUrl = (parentForm != null)
                        ? parentForm.getActionURL()
                        : control.getPage().getContext().getRequest().getRequestURI();
                control.setAttribute("hx-post", actionUrl);
            } else {
                String requestUri = control.getPage().getContext().getRequest().getRequestURI();
                control.setAttribute("hx-get", requestUri);
            }
        }

        // 2. Apply optional fluent hx-* attributes (without overwriting explicit control attributes)
        setIfAbsent(control, "hx-target", target);
        setIfAbsent(control, "hx-swap", swap);
        setIfAbsent(control, "hx-trigger", trigger);
        setIfAbsent(control, "hx-indicator", indicator);
        setIfAbsent(control, "hx-push-url", pushUrl);
        setIfAbsent(control, "hx-confirm", confirm);

        // 3. Ensure ClickUtils.isAjaxRequest(request) recognizes the request
        mergeJsonAttribute(control, "hx-headers", "\"X-Requested-With\": \"XMLHttpRequest\"");

        // 4. Ensure ControlRegistry routes the callback to this control's ID
        mergeJsonAttribute(control, "hx-vals", "\"" + escapeJson(controlId) + "\": \"1\"");
    }

    private boolean hasExplicitHttpMethod(AbstractControl control) {
        return control.hasAttribute("hx-get")
                || control.hasAttribute("hx-post")
                || control.hasAttribute("hx-put")
                || control.hasAttribute("hx-patch")
                || control.hasAttribute("hx-delete");
    }

    private void setIfAbsent(AbstractControl control, String attrName, String value) {
        if (value != null && !value.isBlank() && !control.hasAttribute(attrName)) {
            control.setAttribute(attrName, value);
        }
    }

    private void mergeJsonAttribute(AbstractControl control, String attrName, String keyValueEntry) {
        String existing = control.getAttribute(attrName);
        if (existing == null || existing.isBlank()) {
            control.setAttribute(attrName, "{" + keyValueEntry + "}");
            return;
        }

        String trimmed = existing.trim();
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            String inner = trimmed.substring(1, trimmed.length() - 1).trim();
            if (inner.isEmpty()) {
                control.setAttribute(attrName, "{" + keyValueEntry + "}");
            } else if (!inner.contains(keyValueEntry.split(":")[0])) {
                control.setAttribute(attrName, "{" + inner + ", " + keyValueEntry + "}");
            }
        }
    }

    private Form findParentForm(Control control) {
        Object parent = control.getParent();
        while (parent != null) {
            if (parent instanceof Form form) {
                return form;
            }
            if (parent instanceof Control parentControl) {
                parent = parentControl.getParent();
            } else {
                break;
            }
        }
        return null;
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
