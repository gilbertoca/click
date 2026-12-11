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
package org.apache.click.examples.page.quartz;

import java.util.Collections;
import java.util.List;

import jakarta.servlet.ServletContext;

import org.apache.cayenne.query.Ordering;
import org.apache.cayenne.query.SortOrder;
import org.apache.click.ActionListener;
import org.apache.click.Context;
import org.apache.click.Control;
import org.apache.click.control.ActionButton;
import org.apache.click.control.ActionLink;
import org.apache.click.control.Column;
import org.apache.click.control.Decorator;
import org.apache.click.control.PageLink;
import org.apache.click.control.Table;
import org.apache.click.examples.page.BorderPage;
import org.apache.click.examples.quartz.JobAndSimpleTrigger;
import org.apache.click.examples.quartz.SchedulerService;
import org.apache.click.util.HtmlStringBuffer;
import org.quartz.Trigger.TriggerState;
import org.quartz.ee.servlet.QuartzInitializerListener;
import org.quartz.impl.StdSchedulerFactory;

/**
 * Provides a Quartz Job Schedule search page.
 */
public class QuartzJobSchedulerPage extends BorderPage {

    private static final long serialVersionUID = 1L;

    private static final String DATE_FORMAT = "{0,date,hh:mm a d MMM yy }";

    /**
     * The auto bound refresh button.
     */
    private ActionButton refresh = new ActionButton("refresh");

    // Private Variables ------------------------------------------------------
    private Table table = new Table("table");
    private PageLink editLink = new PageLink("edit", QuartzJobAndTriggerPage.class);
    private ActionLink pauseLink = new ActionLink("pause");
    private ActionLink resumeLink = new ActionLink("resume");
    private ActionLink triggerLink = new ActionLink("trigger");
    private ActionLink interruptLink = new ActionLink("interrupt");
    private ActionLink deleteLink = new ActionLink("delete");
    private ActionButton newJob = new ActionButton("newJob");

    private SchedulerService schedulerService;

    // Constructor ------------------------------------------------------------
    public QuartzJobSchedulerPage() {
        // Add button
        addControl(refresh);

        // Table
        addControl(table);
        table.setAttribute("class", Table.CLASS_SIMPLE);
        table.setSortable(true);
        table.setStyle("margin-left", "0.25em;");

        // Define columns
        Column column = new Column("job.key.name", "Job Name");
        column.setTitleProperty("job.description");
        table.addColumn(column);

        final Column statusColumn = new Column("triggerStateAsString", "Status");
        statusColumn.setEscapeHtml(false);
        statusColumn.setDecorator(new Decorator() {
            public String render(Object row, Context context) {
                JobAndSimpleTrigger jobAndTrigger = (JobAndSimpleTrigger) row;
                switch (jobAndTrigger.getTriggerState()) {
                    case NONE:
                        return "<span style='color:red'>None</span>";
                    case NORMAL:
                        return "<span style='color:blue'>Normal</span>";
                    case PAUSED:
                        return "<span style='color:red'>Paused</span>";
                    case BLOCKED:
                        return "<span style='color:green'>Running</span>";
                    case COMPLETE:
                        return "<span style='color:black'>Complete</span>";
                    case ERROR:
                        return "<span style='color:red'>Error</span>";
                    default:
                        return "Unknown";
                }
            }
        });
        table.addColumn(statusColumn);

        table.addColumn(new Column("interval"));

        column = new Column("trigger.nextFireTime", "Next Run");
        column.setFormat(DATE_FORMAT);
        table.addColumn(column);

        column = new Column("trigger.startTime", "First Run");
        column.setFormat(DATE_FORMAT);
        table.addColumn(column);

        column = new Column("trigger.previousFireTime", "Last Run");
        column.setFormat(DATE_FORMAT);
        table.addColumn(column);

        // Initialized action column links
        editLink.setAttribute("class", "actionIcon");
        editLink.setTitle("Edit Job");
        addControl(editLink);

        pauseLink.setAttribute("class", "actionIcon");
        pauseLink.setTitle("Pause Job");
        pauseLink.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                String name = pauseLink.getValue();
                getSchedulerService().pauseJob(name);
                setFlashMessage("Paused job '" + name + "'");
                return true;
            }
        });
        addControl(pauseLink);

        interruptLink.setAttribute("class", "actionIcon");
        interruptLink.setTitle("Interrupt Running Job");
        interruptLink.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                String name = interruptLink.getValue();
                if (getSchedulerService().interruptJob(name)) {
                    setFlashMessage("Interrupted job '" + name + "'");
                } else {
                    setFlashMessage("Could not interrupt job '" + name + "'");
                }
                return true;
            }
        });
        addControl(interruptLink);

        triggerLink.setAttribute("class", "actionIcon");
        triggerLink.setTitle("Trigger Job");
        triggerLink.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                String name = triggerLink.getValue();
                getSchedulerService().triggerJob(name);
                setFlashMessage("Triggered job '" + name + "'");
                return true;
            }
        });
        addControl(triggerLink);

        resumeLink.setAttribute("class", "actionIcon");
        resumeLink.setTitle("Resume Job");
        resumeLink.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                String name = resumeLink.getValue();
                getSchedulerService().resumeJob(name);
                setFlashMessage("Resumed job '" + name + "'");
                return true;
            }
        });
        addControl(resumeLink);

        deleteLink.setAttribute("class", "actionIcon");
        deleteLink.setTitle("Delete Job");
        String confirmMessage = getMessage("deleteConfirm", "Job");
        deleteLink.setAttribute("onclick", "return window.confirm('" + confirmMessage + "')");
        deleteLink.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                String name = deleteLink.getValue();
                if (getSchedulerService().deleteJob(name)) {
                    setFlashMessage("Deleted job '" + name + "'");
                } else {
                    setFlashMessage("Could not delete " + name);
                }
                return true;
            }
        });
        addControl(deleteLink);

        // Add table action column if user has edit or delete permissions
        final Column actionColumn = new Column("action");

        // Render action controls based on users permission
        actionColumn.setDecorator(new Decorator() {
            public String render(Object object, Context context) {
                JobAndSimpleTrigger jobAndTrigger = (JobAndSimpleTrigger) object;
                String jobName = jobAndTrigger.getJob().getKey().getName();

                HtmlStringBuffer buffer = new HtmlStringBuffer();

                editLink.setParameter("job.name", jobName);
                editLink.render(buffer);

                buffer.append(" | ");
                deleteLink.setValue(jobName);
                deleteLink.render(buffer);

                if (!getSchedulerService().isPaused()) {

                    if (jobAndTrigger.getTriggerState() == TriggerState.PAUSED) {
                        buffer.append(" | ");
                        resumeLink.setValue(jobName);
                        resumeLink.render(buffer);

                    } else {
                        buffer.append(" | ");
                        pauseLink.setValue(jobName);
                        pauseLink.render(buffer);
                    }

                    buffer.append(" | ");
                    triggerLink.setValue(jobName);
                    triggerLink.render(buffer);

                    if (jobAndTrigger.getTriggerState() == TriggerState.BLOCKED) {
                        buffer.append(" | ");
                        interruptLink.setValue(jobName);
                        interruptLink.render(buffer);
                    }
                }

                return buffer.toString();
            }

        });
        actionColumn.setSortable(false);
        table.addColumn(actionColumn);
        // Add Control Buttons.
        newJob.setActionListener(new ActionListener() {
            private static final long serialVersionUID = 1L;

            public boolean onAction(Control source) {
                setRedirect(QuartzJobAndTriggerPage.class);
                return false;
            }
        });
        addControl(newJob);
    }
    // Event Handlers ---------------------------------------------------------

    @Override
    public void onInit() {
        super.onInit();
        if (getSchedulerService() == null) {
            setFlashMessage(getMessage("jobSchedulerNotAvailableMsg"));
            newJob.setDisabled(true);
        }
    }

    @Override
    public void onRender() {
        super.onRender();
        if (getSchedulerService() != null) {
            List rowList = getSchedulerService().getJobAndTriggerList();
            Collections.sort(rowList, new Ordering("job.key.name", SortOrder.ASCENDING));
            table.setRowList(rowList);
        }
    }
    // Protected Methods ------------------------------------------------------

    protected void setFlashMessage(String message) {
        getContext().setFlashAttribute("flash", message);
    }

    protected SchedulerService getSchedulerService() {
        if (schedulerService == null) {
            ServletContext servletContext = getContext().getServletContext();
            StdSchedulerFactory schedulerFactory = (StdSchedulerFactory) servletContext.getAttribute(QuartzInitializerListener.QUARTZ_FACTORY_KEY);
            if (schedulerFactory != null) {
                schedulerService = new SchedulerService(schedulerFactory);
            }
        }
        return schedulerService;
    }
}
