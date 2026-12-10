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
package org.apache.click.examples.page.ajax.compare;

import java.util.List;
import org.apache.click.ActionResult;
import org.apache.click.Control;
import org.apache.click.ajax.DefaultAjaxBehavior;
import org.apache.click.control.ActionLink;
import org.apache.click.element.Element;
import org.apache.click.element.JsImport;
import org.apache.click.examples.page.BorderPage;

/**
 * An Ajax example using htmx (HTML over the wire) with Click's AjaxBehavior.
 */
public class HtmxAjaxDemoPage extends BorderPage {

    private static final long serialVersionUID = 1L;

    private final ActionLink link = new ActionLink("link", "Make htmx Request");

    public HtmxAjaxDemoPage() {
        link.setId("link-id");

        // Configure htmx attributes declaratively on the Click ActionLink
        link.setAttribute("hx-get", link.getHref());
        link.setAttribute("hx-target", "#result");
        link.setAttribute("hx-swap", "innerHTML");
        link.setAttribute("hx-headers", "{\"X-Requested-With\": \"XMLHttpRequest\"}");
        link.setAttribute("hx-vals", "{\"" + link.getId() + "\": \"1\"}");

        addControl(link);

        link.addBehavior(new DefaultAjaxBehavior() {

            @Override
            public ActionResult onAction(Control source) {
                String now = format.currentDate("MMM, yyyy dd HH:mm:ss");
                String msg = "Hello from htmx at: <strong>" + now + "</strong>";
                return new ActionResult(msg, ActionResult.HTML);
            }
        });
    }

    @Override
    public List<Element> getHeadElements() {
        if (headElements == null) {
            headElements = super.getHeadElements();
            headElements.add(new JsImport("/assets/js/htmx-2.0.11.min.js"));
        }
        return headElements;
    }

}
