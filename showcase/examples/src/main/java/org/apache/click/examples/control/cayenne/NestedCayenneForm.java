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
package org.apache.click.examples.control.cayenne;

import org.apache.click.extras.cayenne.CayenneForm;
import org.apache.cayenne.DataObject;
import org.apache.cayenne.access.DataContext;
import org.apache.click.examples.util.DatabaseInitListener;

/**
 * Provides a CayenneForm which uses a Nested DataContext that is created as a
 * child of the DataContext bound to the current Thread.
 * <p/>
 * Using a nested DataContext allows the form to keep its state across multiple
 * requests even if <code>org.apache.click.extras.cayenne.DataContextFilter</code> is
 * configured to rollback changes after each request, which is the case for
 * click-examples.
 */
public class NestedCayenneForm extends CayenneForm {

    private static final long serialVersionUID = 1L;

    /** A transient reference to a nested DataContext. */
    protected transient DataContext nestedDataContext;

    /**
     * Construct a form for the specified name and DataObject class.
     *
     * @param name the form name
     * @param dataObjectClass the DataObject class
     */
    public NestedCayenneForm(String name, Class<? extends DataObject> dataObjectClass) {
        super(name, dataObjectClass);
    }

    /**
     * Construct a form for the specified DataObject class.
     *
     * @param dataObjectClass the DataObject class
     */
    public NestedCayenneForm(Class<? extends DataObject> dataObjectClass) {
        super(dataObjectClass);
    }

    /**
     * Default constructor.
     */
    public NestedCayenneForm() {
    }

    /**
     * Return the DataContext for this Form.
     *
     * The following heuristics is applied:
     *
     * #1. return the dataObject DataContext if set
     * #2. return the {@link #nestedDataContext} instance if set
     * #3. return a nested DataContext of the thread local DataContext
     *
     * @return a DataContext based on heuristics
     */
    public DataContext getDataContext() {
        // #1 Use DataContext associated with DataObject
        if (dataObject != null) {
            if (dataObject.getObjectContext() != null) {
                return (DataContext)dataObject.getObjectContext();
            }
        }
        // #2 Use nestedDataContext
        if (nestedDataContext != null) {
            return nestedDataContext;
        }

        DataContext dc = super.getDataContext();

        // #3 Create a nested DataContext and cache the reference
        // In 4.2, the ServerRuntime creates new contexts from existing ones
        // If you don't have the runtime, you can use dc.getEntityResolver().getRuntime() 
        // or better, get it from the ServletContext via WebUtil.
        org.apache.cayenne.configuration.server.ServerRuntime runtime =
            (org.apache.cayenne.configuration.server.ServerRuntime)
            org.apache.click.Context.getThreadLocalContext().getServletContext()
                .getAttribute(DatabaseInitListener.CAYENNE_RUNTIME_KEY);

        return nestedDataContext = (DataContext) runtime.newContext(dc);

    }

    /**
     * Override onDestroy not to nullify the dataObject instance each request.
     */
    @Override
    public void onDestroy() {
        // CayenneForm.onDestroy nullifies the dataObject. Below a
        // reference is kept to the cached dataObject
        DataObject temp = dataObject;
        super.onDestroy();
        dataObject = temp;
    }
}
