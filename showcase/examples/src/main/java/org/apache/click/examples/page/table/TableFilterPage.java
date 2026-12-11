/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://apache.org
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.click.examples.page.table;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.annotation.Resource;
import org.apache.click.control.Column;
import org.apache.click.control.Form;
import org.apache.click.control.Option;
import org.apache.click.control.Select;
import org.apache.click.control.Table;
import org.apache.click.dataprovider.DataProvider;
import org.apache.click.examples.domain.Customer;
import org.apache.click.examples.page.BorderPage;
import org.apache.click.examples.service.CustomerService;
import org.springframework.stereotype.Component;

/**
 * Demonstrates built-in AJAX column header filtering using
 * {@link Column#setFilterBy(String)} and
 * {@link Column#setFilterField(org.apache.click.control.Field)}.
 */
@Component
public class TableFilterPage extends BorderPage {

    private static final long serialVersionUID = 1L;

    private final Form form = new Form("form");
    private final Table table = new Table("table");
    private final Select investmentsSelect = new Select();

    @Resource(name = "customerService")
    private CustomerService customerService;

    public TableFilterPage() {
        form.setNoLayout(true);

        table.setClass(Table.CLASS_ITS);
        table.setPageSize(10);
        table.setShowBanner(true);
        table.setSortable(true);

        table.addColumn(new Column("id"));

        // 1. Default text filter (submits via AJAX on Enter)
        Column nameCol = new Column("name");
        nameCol.setFilterBy("name");
        table.addColumn(nameCol);

        Column emailCol = new Column("email");
        emailCol.setAutolink(true);
        emailCol.setFilterBy("email");
        table.addColumn(emailCol);

        // 2. Custom Select filterField (submits via AJAX on change)
        Column investmentsCol = new Column("investments");
        investmentsCol.setFilterField(investmentsSelect);
        table.addColumn(investmentsCol);

        table.setDataProvider(new DataProvider<Customer>() {
            @Override
            public List<Customer> getData() {
                Map<String, String> filters = table.getFilters();
                String nameFilter = filters.getOrDefault("name", "").toLowerCase();
                String emailFilter = filters.getOrDefault("email", "").toLowerCase();
                String invFilter = filters.getOrDefault("investments", "");

                return customerService.getCustomers().stream()
                        .filter(c -> nameFilter.isEmpty()
                        || (c.getName() != null && c.getName().toLowerCase().contains(nameFilter)))
                        .filter(c -> emailFilter.isEmpty()
                        || (c.getEmail() != null && c.getEmail().toLowerCase().contains(emailFilter)))
                        .filter(c -> invFilter.isEmpty()
                        || invFilter.equals(c.getInvestments()))
                        .collect(Collectors.toList());
            }
        });

        form.add(table);
        addControl(form);
    }

    @Override
    public void onInit() {
        super.onInit();

        investmentsSelect.add(new Option("", "All"));
        for (String category : customerService.getInvestmentCategories()) {
            investmentsSelect.add(new Option(category));
        }
    }
}
