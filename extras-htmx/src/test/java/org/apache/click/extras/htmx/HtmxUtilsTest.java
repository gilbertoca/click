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

import jakarta.servlet.http.HttpServletResponse;
import junit.framework.TestCase;
import org.apache.click.ActionResult;
import org.apache.click.MockContext;
import org.apache.click.control.Label;

public class HtmxUtilsTest extends TestCase {

    public void testIsHtmxRequest() {
        MockContext context = MockContext.initContext();
        assertFalse(HtmxUtils.isHtmxRequest(context));

        context.getMockRequest().addHeader("HX-Request", "true");
        assertTrue(HtmxUtils.isHtmxRequest(context));
    }

    public void testResponseHeaders() {
        MockContext context = MockContext.initContext();

        HtmxUtils.trigger(context, "cartUpdated");
        HtmxUtils.retarget(context, "#toast");
        HtmxUtils.reswap(context, "outerHTML");
        HtmxUtils.pushUrl(context, "/orders?added=1");
        
        HttpServletResponse response = context.getResponse();
        assertEquals("cartUpdated", response.getHeader("HX-Trigger"));
        assertEquals("#toast", response.getHeader("HX-Retarget"));
        assertEquals("outerHTML", response.getHeader("HX-Reswap"));
        assertEquals("/orders?added=1", response.getHeader("HX-Push-Url"));
    }

    public void testOobControlAndCombine() {
        MockContext.initContext();

        Label badge = new Label("cartCount", "3 itens");
        String oobBadge = HtmxUtils.oobControl(badge);
        String oobToast = HtmxUtils.oobHtml("toastArea", "<strong>Salvo!</strong>");

        ActionResult result = HtmxUtils.combine("<p>Linha adicionada</p>", oobBadge, oobToast);

        assertEquals(ActionResult.HTML, result.getContentType());
        String html = result.getContent();
        System.out.println("HTML PURO " + html);
        assertTrue(html.contains("<p>Linha adicionada</p>"));
        assertTrue(html.contains("<div id=\"cartCount\" hx-swap-oob=\"innerHTML\">3 itens</div>"));
        assertTrue(html.contains("<div id=\"toastArea\" hx-swap-oob=\"innerHTML\"><strong>Salvo!</strong></div>"));
    }
}
