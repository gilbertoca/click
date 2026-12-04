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
package org.apache.click.control;

import junit.framework.TestCase;
import org.apache.click.MockContext;

public class TableFilterFieldTest extends TestCase {

    public void testSelectFilterFieldRenderingAndAjaxBinding() {
        MockContext context = MockContext.initContext();

        Form form = new Form("form");
        Table table = new Table("table");

        // 1. Coluna padrão (sem filterField) -> mantém <input type="text">
        Column nameCol = new Column("name", "Name");
        nameCol.setFilterBy("customer.name");
        table.addColumn(nameCol);

        // 2. Coluna com Select como filterField -> renderiza <select>
        Select statusSelect = new Select();
        statusSelect.add(new Option("", "Todas"));
        statusSelect.add(new Option("AGENDADA", "Agendada"));
        statusSelect.add(new Option("REALIZADA", "Realizada"));

        Column statusCol = new Column("situacao", "Situação");
        statusCol.setFilterBy("situacao");
        statusCol.setFilterField(statusSelect);
        table.addColumn(statusCol);

        form.add(table);
        table.onInit();

        // Simula requisição de filtro enviada pelo Select
        context.getMockRequest().setParameter("table_filter_situacao", "REALIZADA");
        table.onProcess();

        // Verifica se o valor foi capturado normalmente em table.getFilters()
        assertEquals("REALIZADA", statusCol.getFilterValue());
        assertEquals("REALIZADA", table.getFilters().get("situacao"));

        // Verifica o HTML renderizado no cabeçalho
        String html = table.toString();
        assertTrue("Default filter column should render text input",
                html.contains("<input type=\"text\" name=\"table_filter_name\""));
        assertTrue("Custom Select filterField should render <select> with expected name",
                html.contains("<select name=\"table_filter_situacao\""));
        assertTrue("Custom Select filterField should trigger Click.filterTableAjax on change",
                html.contains("Click.filterTableAjax(this, 'table', 'table-filterLink')"));
        assertTrue("Selected option should remain selected after rendering",
                html.contains("<option selected=\"selected\" value=\"REALIZADA\">Realizada</option>"));
    }

    public void testFilterFieldHeadElementsPropagatedByTable() {
        MockContext.initContext();

        Table table = new Table("table");
        TextField customField = new TextField() {
            @Override
            public java.util.List<org.apache.click.element.Element> getHeadElements() {
                java.util.List<org.apache.click.element.Element> list = super.getHeadElements();
                list.add(new org.apache.click.element.JsImport("/custom/filter-widget.js"));
                return list;
            }
        };

        Column col = new Column("createdAt");
        col.setFilterBy("createdAt");
        col.setFilterField(customField);
        table.addColumn(col);

        String headHtml = table.getHeadElements().toString();
        assertTrue("Table should propagate filterField head elements",
                headHtml.contains("/custom/filter-widget.js"));
    }

    public void testSetFilterFieldWithoutExplicitFilterByDefaultsToColumnName() {
        MockContext.initContext();

        Select select = new Select();
        select.add(new Option("ATIVO", "Ativo"));

        // 1. Sem setFilterBy -> assume column.getName() automaticamente
        Column colAuto = new Column("status");
        colAuto.setFilterField(select);
        assertTrue(colAuto.isFilterable());
        assertEquals("status", colAuto.getFilterBy());

        // 2. Com setFilterBy explícito depois -> preserva a expressão customizada
        colAuto.setFilterBy("cliente.status");
        assertEquals("cliente.status", colAuto.getFilterBy());

        // 3. Coluna sem filtro -> não é filtrável e getFilters() nunca recebe chave null
        Column plainCol = new Column("id");
        assertFalse(plainCol.isFilterable());
        assertNull(plainCol.getFilterField());
    }

}
