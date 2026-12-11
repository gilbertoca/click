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
package org.apache.click.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import jakarta.servlet.ServletContext;

import org.apache.click.Context;
import org.apache.click.Page;

import org.apache.click.util.ClickUtils;
import org.apache.click.util.ErrorReport;
import org.apache.commons.lang3.Validate;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.apache.velocity.exception.ParseErrorException;
import org.apache.velocity.exception.ResourceNotFoundException;
import org.apache.velocity.exception.TemplateInitException;
import org.apache.velocity.runtime.RuntimeConstants;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.apache.velocity.tools.view.WebappResourceLoader;

/**
 * Provides a <a target="_blank" href="http://velocity.apache.org//">Velocity</a> TemplateService class.
 * <p>
 * Velocity provides a simple to use, but powerful and performant templating engine
 * for the Click Framework. The Velocity templating engine is configured and accessed
 * by this VelocityTemplateService class.
 * Velocity is the default templating engine used by Click and the Velocity class
 * dependencies are included in the standard Click JAR file.
 * <p>
 * You can also instruct Click to use a different template service implementation.
 * Please see {@link TemplateService} for more details.
 * <p>
 * To see how to use the Velocity templating language please see the
 * <a target="blank" href="../../../../../velocity/VelocityUsersGuide.pdf">Velocity Users Guide</a>.
 *
 * <h3>Velocity Configuration</h3>
 * The VelocityTemplateService is the default template service used by Click,
 * so it does not require any specific configuration.
 * However if you wanted to configure this service specifically in your
 * <code>click.xml</code> configuration file you would add the following XML element.
 *
 * <pre class="codeConfig">
 * &lt;<span class="red">template-service</span> classname="<span class="blue">org.apache.click.service.VelocityTemplateService</span>"/&gt; </pre>
 *
 * <h4>Velocity Properties</h4>
 *
 * The Velocity runtime engine is configured through a series of properties when the
 * VelocityTemplateService is initialized.  The default Velocity properties set are:
 *
 * <pre class="codeConfig">
 * resource.loader=<span class="blue">webapp</span>, <span class="red">class</span>
 *
 * <span class="blue">webapp</span>.resource.loader.class=org.apache.velocity.tools.view.WebappResourceLoader
 * <span class="blue">webapp</span>.resource.loader.cache=[true|false] &nbsp; <span class="green">#depending on application mode</span>
 * <span class="blue">webapp</span>.resource.loader.modificationCheckInterval=0 <span class="green">#depending on application mode</span>
 *
 * <span class="red">class.resource</span>.loader.class=org.apache.velocity.runtime.loader.ClasspathResourceLoader
 * <span class="red">class.resource</span>.loader.cache=[true|false] &nbsp; <span class="green">#depending on application mode</span>
 * <span class="red">class.resource</span>.loader.modificationCheckInterval=0 <span class="green">#depending on application mode</span>
 *
 * velocimacro.library.autoreload=[true|false] <span class="green">#depending on application mode</span>
 * velocimacro.library=click/VM_global_library.vm
 * </pre>
 *
 * This service uses the Velocity Tools WebappResourceLoader for loading templates.
 * This avoids issues associate with using the Velocity FileResourceLoader on JEE
 * application servers.
 * <p>
 * See the Velocity
 * <a target="topic" href="../../../../../velocity/developer-guide.html#Velocity Configuration Keys and Values">Developer Guide</a>
 * for details about these properties. Note when the application is in <code>trace</code> mode
 * the Velocity properties used will be logged on startup.
 * <p>
 * If you want to add some of your own Velocity properties, or replace Click's
 * properties, add a <span class="blue"><code>velocity.properties</code></span> file in the <code>WEB-INF</code>
 * directory. Click will automatically pick up this file and load these properties.
 * <p>
 * As a example say we have our own Velocity macro library called
 * <code>mycorp.vm</code> we can override the default <code>velocimacro.library</code>
 * property by adding a <code>WEB-INF/velocity.properties</code> file to our web
 * application. In this file we would then define the property as:
 *
 * <pre class="codeConfig">
 * velocimacro.library=<span class="blue">mycorp.vm</span> </pre>
 *
 * Note do not place Velocity macros under the WEB-INF directory as the Velocity
 * ResourceManager will not be able to load them.
 * <p>
 * The simplest way to set your own macro file is to add a file named <span class="blue"><code>macro.vm</code></span>
 * under your web application's root directory. At startup Click will first check to see
 * if this file exists, and if it does it will use it instead of <code>click/VM_global_library.vm</code>.
 *
 * <h3>Application Modes and Caching</h3>
 *
 * <h4>Production and Profile Mode</h4>
 *
 * When the Click application is in <code>production</code> or <code>profile</code> mode Velocity caching
 * is enabled. With caching enables page templates and macro files are loaded and
 * parsed once and then are cached for use with later requests. When in
 * <code>production</code> or <code>profile</code> mode the following Velocity runtime
 * properties are set:
 *
 * <pre class="codeConfig">
 * webapp.resource.loader.cache=true
 * webapp.resource.loader.modificationCheckInterval=0
 *
 * class.resource.loader.cache=true
 * class.resource.loader.modificationCheckInterval=0
 *
 * velocimacro.library.autoreload=false </pre>
 *
 * When running in these modes the {@link ConsoleLogService} will be configured
 * to use
 *
 * <h4>Development and Debug Modes</h4>
 *
 * When the Click application is in <code>development</code>, <code>debug</code> or <code>trace</code>
 * modes Velocity caching is disabled. When caching is disabled page templates
 * and macro files are reloaded and parsed when ever they changed. With caching
 * disabled the following Velocity
 * runtime properties are set:
 *
 * <pre class="codeConfig">
 * webapp.resource.loader.cache=false
 *
 * class.resource.loader.cache=false
 *
 * velocimacro.library.autoreload=true </pre>
 *
 * Disabling caching is useful for application development where you can edit page
 * templates on a running application server and see the changes immediately.
 * <p>
 * <b>Please Note</b> Velocity caching should be used for production as Velocity
 * template reloading is much much slower and the process of parsing and
 * introspecting templates and macros can use a lot of memory.
 *
 * <h3>Velocity Logging</h3>
 * Velocity logging is very verbose at the best of times, so this service
 * keeps the logging level at <code>ERROR</code> in all modes except <code>trace</code>
 * mode where the Velocity logging level is set to <code>WARN</code>.
 * <p>
 * If you are having issues with some Velocity page templates or macros please
 * switch the application mode into <code>trace</code> so you can see the warning
 * messages provided.
 * <p>
 * To support the use of Click <code>LogService</code> classes inside the Velocity
 * runtime a {@link LogChuteAdapter} class is provided. This class wraps the
 * Click LogService with a Velocity <code>LogChute</code> so the Velocity runtime can
 * use it for logging messages to.
 * <p>
 * If you are using LogServices other than {@link ConsoleLogService} you will
 * probably configure that service to filter out Velocity's verbose <code>INFO</code>
 * level messages.
 */
public class VelocityTemplateService implements TemplateService {

    // -------------------------------------------------------------- Constants

    /**
     * The default velocity properties filename: &nbsp;
     * "<code>/WEB-INF/velocity.properties</code>".
     */
    protected static final String DEFAULT_TEMPLATE_PROPS = "/WEB-INF/velocity.properties";

    /** The click error page template path. */
    protected static final String ERROR_PAGE_PATH = "/click/error.htm";

    /**
     * The user supplied macro file name: &nbsp; "<code>macro.vm</code>".
     */
    protected static final String MACRO_VM_FILE_NAME = "macro.vm";

    /** The click not found page template path. */
    protected static final String NOT_FOUND_PAGE_PATH = "/click/not-found.htm";

    /**
     * The global Velocity macro file path: &nbsp;
     * "<code>/click/VM_global_library.vm</code>".
     */
    protected static final String VM_FILE_PATH = "/click/VM_global_library.vm";

    // -------------------------------------------------------------- Variables

    /** The application configuration service. */
    protected ConfigService configService;

    /** The /click/error.htm page template has been deployed. */
    protected boolean deployedErrorTemplate;

    /** The /click/not-found.htm page template has been deployed. */
    protected boolean deployedNotFoundTemplate;

    /** The VelocityEngine instance. */
    protected VelocityEngine velocityEngine = new VelocityEngine();

    // --------------------------------------------------------- Public Methods

    /**
     * @see TemplateService#onInit(ServletContext)
     *
     * @param servletContext the application servlet velocityContext
     * @throws Exception if an error occurs initializing the Template Service
     */
    public void onInit(ServletContext servletContext) throws Exception {

        Validate.notNull(servletContext, "Null servletContext parameter");

        this.configService = ClickUtils.getConfigService(servletContext);

        // Velocity 2.3+ uses SLF4J by default. 
        // We no longer need to manually set log levels or LogChuteAdapters.
        // The engine will use the SLF4J configuration of your application.
        
        // Set ServletContext instance for WebappResourceLoader
        velocityEngine.setApplicationAttribute(ServletContext.class.getName(),
                                               configService.getServletContext());

        // Load velocity properties
        Properties properties = getInitProperties();

        // Initialize VelocityEngine
        velocityEngine.init(properties);

        // REMOVED: LogChuteAdapter and ProductionMode log level overrides.
        // Use logback.xml or slf4j config to control Velocity's output now.
        
        // Attempt to load click error page and not found templates from the
        // web click directory, falling back to built-in templates when absent
        try {
            if (servletContext.getResource(ERROR_PAGE_PATH) != null) {
                velocityEngine.getTemplate(ERROR_PAGE_PATH);
                deployedErrorTemplate = true;
            } else if (configService.getLogService().isDebugEnabled()) {
                configService.getLogService().debug(
                    "custom '" + ERROR_PAGE_PATH + "' not found; using built-in fallback 'META-INF/resources" + ERROR_PAGE_PATH + "'");
            }
        } catch (ResourceNotFoundException rnfe) {
            deployedErrorTemplate = false;
        }

        try {
            if (servletContext.getResource(NOT_FOUND_PAGE_PATH) != null) {
                velocityEngine.getTemplate(NOT_FOUND_PAGE_PATH);
                deployedNotFoundTemplate = true;
            } else if (configService.getLogService().isDebugEnabled()) {
                configService.getLogService().debug(
                    "custom '" + NOT_FOUND_PAGE_PATH + "' not found; using built-in fallback 'META-INF/resources" + NOT_FOUND_PAGE_PATH + "'");
            }
        } catch (ResourceNotFoundException rnfe) {
            deployedNotFoundTemplate = false;
        }
    }

    /**
     * @see TemplateService#onDestroy()
     */
    @Override
    public void onDestroy() {
        // Dereference any allocated objects
        velocityEngine = null;
        configService = null;
    }

    /**
     * @see TemplateService#renderTemplate(Page, Map, Writer)
     *
     * @param page the page template to render
     * @param model the model to merge with the template and render
     * @param writer the writer to send the merged template and model data to
     * @throws IOException if an IO error occurs
     * @throws TemplateException if template error occurs
     */
    @Override
    public void renderTemplate(Page page, Map<String, ?> model, Writer writer)
        throws IOException, TemplateException {

        String templatePath = page.getTemplate();

        if (!deployedErrorTemplate && templatePath.equals(ERROR_PAGE_PATH)) {
            templatePath = "META-INF/resources" + ERROR_PAGE_PATH;
        }
        if (!deployedNotFoundTemplate && templatePath.equals(NOT_FOUND_PAGE_PATH)) {
            templatePath = "META-INF/resources" + NOT_FOUND_PAGE_PATH;
        }

        internalRenderTemplate(templatePath, page, model, writer);
    }

    /**
     * @see TemplateService#renderTemplate(String, Map, Writer)
     *
     * @param templatePath the path of the template to render
     * @param model the model to merge with the template and render
     * @param writer the writer to send the merged template and model data to
     * @throws IOException if an IO error occurs
     * @throws TemplateException if an error occurs
     */
    @Override
    public void renderTemplate(String templatePath, Map<String, ?> model, Writer writer)
        throws IOException, TemplateException {

        internalRenderTemplate(templatePath, null, model, writer);
    }

    // Protected Methods ------------------------------------------------------

    /**
     * Return the Velocity Engine initialization properties.
     *
     * @return the Velocity Engine initialization properties
     * @throws MalformedURLException if a resource cannot be loaded
     */
    protected Properties getInitProperties() throws MalformedURLException {

        final Properties velProps = new Properties();

        // Set default velocity runtime properties.
        velProps.setProperty(RuntimeConstants.RESOURCE_LOADER, "webapp, class");
        velProps.setProperty("webapp.resource.loader.class", WebappResourceLoader.class.getName());
        velProps.setProperty("class.resource.loader.class", ClasspathResourceLoader.class.getName());

        // Velocity 2.3 Backward Compatibility Flags
        velProps.setProperty("space.gobbling", "bc");
        velProps.setProperty("velocimacro.enable_bc_mode", "true");
        velProps.setProperty("parser.allow_hyphen_in_identifiers", "true");
        
        if (configService.isProductionMode() || configService.isProfileMode()) {
            velProps.put("webapp.resource.loader.cache", "true");
            velProps.put("webapp.resource.loader.modificationCheckInterval", "0");
            velProps.put("class.resource.loader.cache", "true");
            velProps.put("class.resource.loader.modificationCheckInterval", "0");
            velProps.put("velocimacro.library.autoreload", "false");

        } else {
            velProps.put("webapp.resource.loader.cache", "false");
            velProps.put("class.resource.loader.cache", "false");
            velProps.put("velocimacro.library.autoreload", "true");
        }

        // REMOVED: RUNTIME_LOG_LOGSYSTEM_CLASS (Velocity 2.x uses SLF4J automatically)
        
        velProps.put("directive.if.tostring.nullcheck", "false");

        // Use 'macro.vm' exists set it as default VM library
        ServletContext servletContext = configService.getServletContext();
        URL macroURL = servletContext.getResource("/" + MACRO_VM_FILE_NAME);
        if (macroURL != null) {
            velProps.put("velocimacro.library", "/" + MACRO_VM_FILE_NAME);

        } else {
            // Else use '/click/VM_global_library.vm' if available.
            URL globalMacroURL = servletContext.getResource(VM_FILE_PATH);
            if (globalMacroURL != null) {
                velProps.put("velocimacro.library", VM_FILE_PATH);

            } else {
                // Else use '/WEB-INF/classes/macro.vm' if available.
                String webInfMacroPath = "/WEB-INF/classes/macro.vm";
                URL webInfMacroURL = servletContext.getResource(webInfMacroPath);
                if (webInfMacroURL != null) {
                    velProps.put("velocimacro.library", webInfMacroPath);
                }
            }
        }

        // Set the character encoding
        String charset = configService.getCharset();
        if (charset != null) {
            velProps.put("input.encoding", charset);
        }

        // Load user velocity properties.
        Properties userProperties = new Properties();

        String filename = DEFAULT_TEMPLATE_PROPS;

        InputStream inputStream = servletContext.getResourceAsStream(filename);

        if (inputStream != null) {
            try {
                userProperties.load(inputStream);

            } catch (IOException ioe) {
                String message = "error loading velocity properties file: "
                    + filename;
                configService.getLogService().error(message, ioe);

            } finally {
                try {
                    inputStream.close();
                } catch (IOException ioe) {
                    // ignore
                }
            }
        }
        // Add user properties.

        for (Map.Entry<?, ?> entry : userProperties.entrySet()) {
            Object pop = velProps.put(entry.getKey(), entry.getValue());

            LogService logService = configService.getLogService();
            if (pop != null && logService.isDebugEnabled()) {
                String message = "user defined property '" + entry.getKey()
                        + "=" + entry.getValue() + "' replaced default property '"
                        + entry.getKey() + "=" + pop + "'";
                logService.debug(message);
            }
        }

        ConfigService configService_ = ClickUtils.getConfigService(servletContext);
        LogService logger = configService_.getLogService();
        if (logger.isTraceEnabled()) {
            TreeMap<Object, Object> sortedPropMap = new TreeMap<>();

            for (Map.Entry<?, ?> entry : velProps.entrySet()) {
                sortedPropMap.put(entry.getKey(), entry.getValue());
            }

            logger.trace("velocity properties: " + sortedPropMap);
        }

        return velProps;
    }

    /**
     * Provides the underlying Velocity template rendering.
     *
     * @param templatePath the template path to render
     * @param page the page template to render
     * @param model the model to merge with the template and render
     * @param writer the writer to send the merged template and model data to
     * @throws IOException if an IO error occurs
     * @throws TemplateException if template error occurs
     */
    protected void internalRenderTemplate(String templatePath, Page page, Map<String, ?> model, Writer writer)
        throws IOException, TemplateException {

        @SuppressWarnings("unchecked")
        final VelocityContext velocityContext = new VelocityContext((Map<String, Object>) model);

        try {
            String charset = configService.getCharset();
            Template template = (charset != null) 
                ? velocityEngine.getTemplate(templatePath, charset)
                : velocityEngine.getTemplate(templatePath);

            // Directly merge to the writer - Velocity 2.3 is optimized for this
            template.merge(velocityContext, writer);

        } catch (Exception error) {
            // Standardize your exception handling
            TemplateException te;
            if (error instanceof ParseErrorException pee) {
                te = new TemplateException(pee, pee.getTemplateName(), pee.getLineNumber(), pee.getColumnNumber());
            } else if (error instanceof TemplateInitException tie) {
                te = new TemplateException(tie, tie.getTemplateName(), tie.getLineNumber(), tie.getColumnNumber());
            } else {
                te = new TemplateException(error);
            }

            // Render error report directly to the provided writer
            ErrorReport errorReport = new ErrorReport(te, (page != null ? page.getClass() : null),
                configService.isProductionMode(), Context.getThreadLocalContext().getRequest(), configService.getServletContext());
            
            writer.write(errorReport.toString());
            throw te;

        } finally {
            writer.flush();
            writer.close();
        }
    }

    // Inner Classes ----------------------------------------------------------

    /*
     * NOTE: The LogChuteAdapter inner class was removed in the migration to 
     * Velocity 2.x (Issue #17). Velocity now uses SLF4J natively, making 
     * custom log adapters and the LogChute interface obsolete.
     * 
     * Logging levels should now be configured via the application's 
     * slf4j-provider (e.g., logback.xml or log4j2.xml).
     */
}
