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
import junit.framework.TestCase;
import org.apache.click.ActionResult;
import org.apache.click.Control;
import org.apache.click.MockContext;
import org.apache.click.Page;
import org.apache.click.ajax.AjaxBehavior;
import org.apache.click.control.ActionLink;
import org.apache.click.control.Form;
import org.apache.click.control.Submit;
import org.apache.click.control.TextField;
import org.apache.click.element.Element;
import org.apache.click.element.JsImport;

/**
 * Unit tests for {@link HtmxBehavior}.
 */
public class HtmxBehaviorTest extends TestCase {

    // =========================================================================
    // 1. Fluxo Principal (Happy Path)
    // =========================================================================
    public void testActionLinkDefaultConfiguration() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("link", "Click Me");
        link.setId("link-id");
        HtmxBehavior behavior = new HtmxBehavior("#result", "innerHTML") {
            private static final long serialVersionUID = 1L;

            @Override
            public ActionResult onAction(Control source) {
                return new ActionResult("ok", ActionResult.HTML);
            }
        };
        link.addBehavior(behavior);
        page.addControl(link);

        // Simula o gancho do ciclo de vida do Click antes da renderização
        behavior.preRenderHeadElements(link);
        List<Element> headElements = link.getHeadElements();

        assertEquals(link.getHref(), link.getAttribute("hx-get"));
        assertFalse(link.hasAttribute("hx-post"));
        assertEquals("#result", link.getAttribute("hx-target"));
        assertEquals("innerHTML", link.getAttribute("hx-swap"));
        assertEquals("{\"X-Requested-With\": \"XMLHttpRequest\"}", link.getAttribute("hx-headers"));
        assertEquals("{\"link-id\": \"1\"}", link.getAttribute("hx-vals"));

        boolean hasHtmxScript = headElements.stream()
                .filter(JsImport.class::isInstance)
                .map(JsImport.class::cast)
                .anyMatch(js -> js.getSrc() != null && js.getSrc().contains("/click/htmx/htmx-"));
        assertTrue("JsImport do htmx deve estar presente em headElements", hasHtmxScript);
    }

    /**
     * Estilo TableTest: verifica que o behavior registrado no controle é
     * recuperável e retorna o ActionResult HTML esperado ao ser acionado.
     */
    public void testHtmxBehaviorOnActionResponse() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("link", "Make htmx Request");
        link.setId("link-id");
        link.addBehavior(new HtmxBehavior("#result") {
            private static final long serialVersionUID = 1L;

            @Override
            public ActionResult onAction(Control source) {
                return new ActionResult("Hello from <strong>" + source.getId() + "</strong>", ActionResult.HTML);
            }
        });
        page.addControl(link);

        assertFalse("ActionLink must have a registered HtmxBehavior", link.getBehaviors().isEmpty());

        AjaxBehavior behavior = (AjaxBehavior) link.getBehaviors().toArray()[0];
        assertTrue(behavior instanceof HtmxBehavior);

        ActionResult result = behavior.onAction(link);

        assertNotNull("HtmxBehavior must return an ActionResult", result);
        assertEquals(ActionResult.HTML, result.getContentType());
        assertEquals("Hello from <strong>link-id</strong>", result.getContent());

        // Simula também a fase preResponse (caso o template não renda $headElements)
        behavior.preResponse(link);
        String html = link.toString();
        assertTrue(html.contains("hx-get="));
        assertTrue(html.contains("hx-target=\"#result\""));
        assertTrue(html.contains("hx-vals="));
    }

    public void testFormDefaultConfiguration() {
        MockContext.initContext();
        Page page = new Page();

        Form form = new Form("userForm");
        form.add(new TextField("name"));
        form.add(new Submit("save"));
        HtmxBehavior behavior = new HtmxBehavior("#form-container", "outerHTML");
        form.addBehavior(behavior);
        page.addControl(form);

        behavior.preRenderHeadElements(form);

        assertEquals(form.getActionURL(), form.getAttribute("hx-post"));
        assertFalse(form.hasAttribute("hx-get"));
        assertEquals("#form-container", form.getAttribute("hx-target"));
        assertEquals("outerHTML", form.getAttribute("hx-swap"));
        assertEquals("{\"userForm\": \"1\"}", form.getAttribute("hx-vals"));
    }

    public void testFluentAttributes() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("deleteLink", "Delete");
        HtmxBehavior behavior = new HtmxBehavior("#row-1")
                .swap("delete")
                .trigger("click once")
                .indicator("#spinner")
                .pushUrl("false")
                .confirm("Tem certeza?");
        link.addBehavior(behavior);
        page.addControl(link);

        behavior.preRenderHeadElements(link);

        assertEquals("click once", link.getAttribute("hx-trigger"));
        assertEquals("#spinner", link.getAttribute("hx-indicator"));
        assertEquals("false", link.getAttribute("hx-push-url"));
        assertEquals("Tem certeza?", link.getAttribute("hx-confirm"));
    }

    // =========================================================================
    // 2. Obstáculos e Casos de Borda
    // =========================================================================
    public void testMergesExistingHxValsAndHeaders() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("filterLink");
        link.setAttribute("hx-vals", "{\"page\": 2, \"sort\": \"asc\"}");
        link.setAttribute("hx-headers", "{\"X-Custom\": \"abc\"}");
        HtmxBehavior behavior = new HtmxBehavior("#table");
        link.addBehavior(behavior);
        page.addControl(link);

        behavior.preRenderHeadElements(link);

        String hxVals = link.getAttribute("hx-vals");
        assertTrue(hxVals.contains("\"page\": 2"));
        assertTrue(hxVals.contains("\"sort\": \"asc\""));
        assertTrue(hxVals.contains("\"filterLink\": \"1\""));

        String hxHeaders = link.getAttribute("hx-headers");
        assertTrue(hxHeaders.contains("\"X-Custom\": \"abc\""));
        assertTrue(hxHeaders.contains("\"X-Requested-With\": \"XMLHttpRequest\""));
    }

    public void testPreservesExplicitHttpMethod() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("removeLink");
        link.setAttribute("hx-delete", "/items/42");
        HtmxBehavior behavior = new HtmxBehavior("#item-42");
        link.addBehavior(behavior);
        page.addControl(link);

        behavior.preRenderHeadElements(link);

        assertEquals("/items/42", link.getAttribute("hx-delete"));
        assertFalse(link.hasAttribute("hx-get"));
        assertFalse(link.hasAttribute("hx-post"));
    }

    public void testIncludeJsFalseSkipsHeadImport() {
        MockContext.initContext();
        Page page = new Page();

        ActionLink link = new ActionLink("link");
        HtmxBehavior behavior = new HtmxBehavior("#target").includeJs(false);
        link.addBehavior(behavior);
        page.addControl(link);

        behavior.preRenderHeadElements(link);
        List<Element> headElements = link.getHeadElements();

        boolean hasHtmxScript = headElements.stream()
                .filter(JsImport.class::isInstance)
                .map(JsImport.class::cast)
                .anyMatch(js -> js.getSrc() != null && js.getSrc().contains("/click/htmx/"));
        assertFalse("Não deve adicionar JsImport quando includeJs(false)", hasHtmxScript);
    }

    public void testThrowsExceptionWhenControlHasNoIdOrName() {
        MockContext.initContext();

        ActionLink namelessLink = new ActionLink();
        HtmxBehavior behavior = new HtmxBehavior("#target");
        namelessLink.addBehavior(behavior);

        try {
            behavior.preRenderHeadElements(namelessLink);
            fail("Deveria lançar IllegalStateException quando o controle não possui id nem name");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("id"));
        }
    }
}
