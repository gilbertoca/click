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
package org.apache.click.examples.quartz;

import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SimpleTrigger;
import org.quartz.Trigger.TriggerState;

/**
 * Provides a Quartz Job and Simple Trigger display class.
 */
public class JobAndSimpleTrigger {

    private static final long MS_TO_MINS = 1000L * 60;

    private final JobDetail jobDetail;
    private final SimpleTrigger trigger;
    private final Scheduler scheduler;

    public JobAndSimpleTrigger(JobDetail jobDetail, SimpleTrigger trigger, Scheduler scheduler) {
        this.jobDetail = jobDetail;
        this.trigger = trigger;
        this.scheduler = scheduler;
    }

    public JobDetail getJob() {
        return jobDetail;
    }

    public SimpleTrigger getTrigger() {
        return trigger;
    }

    public TriggerState getTriggerState() {
        try {
            return scheduler.getTriggerState(trigger.getKey());
        } catch (Throwable th) {
            return TriggerState.NONE;
        }
    }

    public String getTriggerStateAsString() {
        switch (getTriggerState()) {
            case NONE:
                return "None";
            case NORMAL:
                return "Normal";
            case PAUSED:
                return "Paused";
            case BLOCKED:
                return "Running";
            case COMPLETE:
                return "Complete";
            case ERROR:
                return "Error";
            default:
                return "Unknown";
        }
    }

    public String getRepeat() {
        long count = trigger.getRepeatCount();

        if (count == -1) {
            return "Continuously";

        } else if (count == 0) {
            return "Run once";

        } else if (count == 1) {
            return "Repeat once";

        } else {
            return "Repeat " + count;
        }
    }

    public String getInterval() {
        long interval = trigger.getRepeatInterval() / MS_TO_MINS;

        if (interval == 1) {
            return "1 min";

        } else if (interval < 60) {
            return "" + interval + " mins";

        } else if (interval == 60) {
            return "1 hour";

        } else {
            return "" + interval / 60 + " hours";
        }
    }

    public boolean isExecuting() throws SchedulerException {
        for (JobExecutionContext context : scheduler.getCurrentlyExecutingJobs()) {
            if (context.getJobDetail().getKey().equals(jobDetail.getKey())) {
                return true;
            }
        }
        return false;
    }
}
