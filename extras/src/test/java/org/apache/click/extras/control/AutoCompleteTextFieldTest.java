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
package org.apache.click.extras.control;

import java.util.ArrayList;
import java.util.List;
import junit.framework.TestCase;
import org.apache.click.MockContext;
import org.apache.click.Page;

public class AutoCompleteTextFieldTest extends TestCase {
    
    public void testParameterRendering() {
        MockContext.initContext();

        AutoCompleteTextField field = new AutoCompleteTextField("id") {
            @Override
            public List<?> getAutoCompleteList(String criteria) {
                return new ArrayList<>();
            }
        };

        field.setParameter("a", "b");

        Page p = new Page();
        p.addControl(field);

        assertEquals(2, field.getHeadElements().size());
        assertTrue(field.getHeadElements().get(1).toString().contains("/click/autocomplete.js"));

        String html = field.toString();
        assertTrue(html.contains("data-click-control=\"autocomplete\""));
        assertTrue(html.contains("data-click-params=\"a=b\""));
        assertTrue(html.contains("data-click-ac-options=\"minChars:1\""));
    }

}
