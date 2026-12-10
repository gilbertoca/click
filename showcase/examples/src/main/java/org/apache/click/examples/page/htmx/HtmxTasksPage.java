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
package org.apache.click.examples.page.htmx;

import java.util.ArrayList;
import java.util.List;
import org.apache.click.ActionResult;
import org.apache.click.Control;
import org.apache.click.control.ActionLink;
import org.apache.click.control.Form;
import org.apache.click.control.Submit;
import org.apache.click.control.TextField;
import org.apache.click.examples.page.BorderPage;
import org.apache.click.extras.htmx.HtmxBehavior;
import org.apache.click.extras.htmx.HtmxUtils;
import org.apache.click.util.ClickUtils;

/**
 * Demonstrates first-class htmx integration using the {@code click-extras-htmx}
 * module ({@link HtmxBehavior} and {@link HtmxUtils}):
 * <ul>
 * <li>Automatic {@code htmx.min.js} head import and {@code hx-*} attribute
 * wiring</li>
 * <li>Server-side Click {@link Form} validation over AJAX</li>
 * <li>Multi-region Out-of-Band (OOB) swaps updating list, form, counter badge,
 * and toast in one response</li>
 * <li>Server-triggered client events via {@code HX-Trigger}</li>
 * </ul>
 */
public class HtmxTasksPage extends BorderPage {

    private static final long serialVersionUID = 1L;

    private static final String SESSION_KEY = "htmxTasksDemoList";

    private final Form taskForm = new Form("taskForm");
    private final TextField titleField = new TextField("title", "New Task", true);
    private final ActionLink clearLink = new ActionLink("clearLink", "Clear All Tasks");

    public HtmxTasksPage() {
        titleField.setSize(40);
        titleField.setPlaceholder("e.g. Migrate Apache Click to Jakarta EE...");
        taskForm.setNoLayout(true);
        taskForm.add(titleField);
        taskForm.add(new Submit("add", "Add Task"));

        // 1. Form submission via htmx: updates #task-list + #taskForm + #task-count + #flash-msg
        taskForm.addBehavior(new HtmxBehavior("#task-list", "innerHTML") {
            private static final long serialVersionUID = 1L;

            @Override
            public ActionResult onAction(Control source) {
                taskForm.onProcess();
                List<String> tasks = getTasks();

                String oobToast = "";
                if (taskForm.isValid()) {
                    tasks.add(titleField.getValue().trim());
                    titleField.setValue("");
                    HtmxUtils.trigger(getContext(), "taskAdded");
                    oobToast = HtmxUtils.oobHtml("flash-msg",
                            "<div class=\"infoMsg\">Task added! (Server sent <code>HX-Trigger: taskAdded</code>)</div>");
                }

                // Re-renders the Form via OOB (either cleared on success or showing validation errors)
                String oobForm = HtmxUtils.oobControl(taskForm);
                String oobBadge = HtmxUtils.oobHtml("task-count", String.valueOf(tasks.size()));

                return HtmxUtils.combine(renderTaskList(tasks), oobForm, oobBadge, oobToast);
            }
        });

        // 2. ActionLink via htmx with hx-confirm: clears list and updates badge + toast in one response
        clearLink.addBehavior(new HtmxBehavior("#task-list", "innerHTML") {
            private static final long serialVersionUID = 1L;

            @Override
            public ActionResult onAction(Control source) {
                List<String> tasks = getTasks();
                tasks.clear();

                String oobBadge = HtmxUtils.oobHtml("task-count", "0");
                String oobToast = HtmxUtils.oobHtml("flash-msg",
                        "<div class=\"warnMsg\">All tasks cleared.</div>");

                return HtmxUtils.combine(renderTaskList(tasks), oobBadge, oobToast);
            }
        }.confirm("Clear all pending tasks?")
        );

        addControl(taskForm);

        addControl(clearLink);

    }

    @SuppressWarnings("unchecked")
    private List<String> getTasks() {
        List<String> tasks = (List<String>) getContext().getSessionAttribute(SESSION_KEY);
        if (tasks == null) {
            tasks = new ArrayList<>();
            tasks.add("Remove legacy Prototype and jQuery dependencies (2.9.0)");
            tasks.add("Create modular click-extras-htmx extension");
            getContext().setSessionAttribute(SESSION_KEY, tasks);
        }
        return tasks;
    }

    private String renderTaskList(List<String> tasks) {
        if (tasks.isEmpty()) {
            return "<p><em>No pending tasks.</em></p>";
        }
        StringBuilder sb = new StringBuilder("<ul>");
        for (String task : tasks) {
            sb.append("<li>").append(ClickUtils.escapeHtml(task)).append("</li>");
        }
        sb.append("</ul>");
        return sb.toString();
    }

    @Override
    public void onRender() {
        List<String> tasks = getTasks();
        addModel("tasksHtml", renderTaskList(tasks));
        addModel("taskCount", tasks.size());
    }
}
