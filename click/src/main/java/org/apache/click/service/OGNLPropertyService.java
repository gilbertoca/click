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
import java.lang.reflect.Member;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.ServletContext;
import ognl.AbstractMemberAccess;

import ognl.MemberAccess;
import ognl.Ognl;
import ognl.OgnlContext;
import ognl.OgnlException;
import ognl.TypeConverter;

import org.apache.click.util.ClassLoaderCache;
import org.apache.click.util.PropertyUtils;

/**
 * Provides an OGNL based property services.
 */
public class OGNLPropertyService implements PropertyService {

    // OGNL Expression cache with support for multiple classloader caching
    private static final ClassLoaderCache<Map<String, Object>> EXPRESSION_CL_CACHE = new ClassLoaderCache<Map<String, Object>>();

    // Protected Variables ---------------------------------------------------
    /**
     * The OGNL object member accessor.
     */
    protected MemberAccess memberAccess;

    /**
     * The OGNL data marshalling type converter.
     */
    protected TypeConverter typeConverter;

    //Public Methods  --------------------------------------------------------
    /**
     * @see PropertyService#onInit(ServletContext)
     *
     * @param servletContext the application servlet context
     * @throws IOException if an IO error occurs initializing the service
     */
    public void onInit(ServletContext servletContext) throws IOException {
    }

    /**
     * @see PropertyService#onDestroy()
     */
    public void onDestroy() {
    }

    /**
     * Return the property value for the given object and property name.
     * <p>
     * For performance and backward compatibility reasons this method uses
     * reflection internally to get the property value.
     * <p>
     * This method is thread-safe, and caches reflected accessor methods in an
     * internal synchronized cache
     * <p>
     * If the given source object is a <code>Map</code> this method will simply
     * return the value for the given key name.
     *
     * @see PropertyService#getValue(Object, String)
     *
     * @param source the source object
     * @param name the name of the property
     * @return the property value for the given source object and property name
     */
    public Object getValue(Object source, String name) {
        return PropertyUtils.getValue(source, name);
    }

    /**
     * Return the property value for the given object and property name.
     * <p>
     * For performance and backward compatibility reasons this method uses
     * reflection internally to get the property value.
     * <p>
     * This method uses reflection internally to get the property value.
     * <p>
     * This method caches the reflected property methods in the given Map cache.
     * You must NOT modify the cache. Also note cache is ONLY valid for the
     * current thread, as access to the cache is not synchronized. If you need
     * multi-threaded access to shared cache use a thread-safe Map object, such
     * as <code>Collections.synchronizedMap(new HashMap())</code>.
     * <p>
     * If the given source object is a <code>Map</code> this method will simply
     * return the value for the given key name.
     *
     * @see PropertyService#getValue(Object, String, Map)
     *
     * @param source the source object
     * @param name the name of the property
     * @param cache the cache of reflected property Method objects, do NOT
     * modify this cache
     * @return the property value for the given source object and property name
     */
    public Object getValue(Object source, String name, Map<?, ?> cache) {
        return PropertyUtils.getValue(source, name, cache);
    }

    /**
     * Set the named property value on the target object using the OGNL library.
     *
     * @see PropertyService#setValue(Object, String, Object)
     *
     * @param target the target object to set the property of
     * @param name the name of the property to set
     * @param value the property value to set
     */
    public void setValue(Object target, String name, Object value) {
        // 1. OGNL 3.4+ returns OgnlContext, not a Map
        // 2. The signature is now: (root, memberAccess, classResolver, converter)
        OgnlContext ognlContext = Ognl.createDefaultContext(
                target,
                getMemberAccess(),
                new ognl.DefaultClassResolver(), // Add this missing ClassResolver
                getTypeConverter()
        );

        try {
            // Cast to ConcurrentHashMap to use the atomic computeIfAbsent
            ConcurrentHashMap<String, Object> cache = (ConcurrentHashMap<String, Object>) getExpressionCache();

            Object expression = cache.computeIfAbsent(name, key -> {
                try {
                    return Ognl.parseExpression(key);
                } catch (OgnlException e) {
                    // Wrap checked exception for the lambda
                    throw new RuntimeException("Failed to parse OGNL expression: " + key, e);
                }
            });

            Ognl.setValue(expression, ognlContext, target, value);

        } catch (OgnlException oe) {
            throw new RuntimeException(oe.toString(), oe);
        }
    }

    // Protected Methods ------------------------------------------------------
    /**
     * Return the OGNL object MemberAccess instance.
     *
     * @return the OGNL object MemberAccess instance
     */
    protected MemberAccess getMemberAccess() {
        if (memberAccess == null) {
            memberAccess = new AbstractMemberAccess() {
                @Override
                public boolean isAccessible(OgnlContext oc, Object o, Member member, String string) {
                    int modifiers = member.getModifiers();
                    // Allow public, protected, and private to match @Bindable's intent
                    return Modifier.isPublic(modifiers)
                            || Modifier.isProtected(modifiers)
                            || Modifier.isPrivate(modifiers);
                }

                @Override
                public Object setup(OgnlContext context, Object target, Member member, String propertyName) {
                    Object result = null;
                    if (member instanceof java.lang.reflect.AccessibleObject) {
                        java.lang.reflect.AccessibleObject ao = (java.lang.reflect.AccessibleObject) member;
                        // JDK 17: canAccess() is preferred over isAccessible()
                        if (!ao.canAccess(target)) {
                            result = Boolean.FALSE;
                            ao.setAccessible(true); // This requires --add-opens
                        }
                    }
                    return result;
                }

                @Override
                public void restore(OgnlContext context, Object target, Member member, String propertyName, Object state) {
                    if (state != null && member instanceof java.lang.reflect.AccessibleObject) {
                        ((java.lang.reflect.AccessibleObject) member).setAccessible((Boolean) state);
                    }
                }
            };
        }
        return memberAccess;
    }

    /**
     * Return the OGNL data marshalling TypeConverter instance.
     *
     * @return the OGNL data marshalling TypeConverter instance
     */
    protected TypeConverter getTypeConverter() {
        if (typeConverter == null) {
            typeConverter = new OGNLTypeConverter();
        }

        return typeConverter;
    }

    // Private Methods --------------------------------------------------------
    private static Map<String, Object> getExpressionCache() {
        Map<String, Object> expressionCache = EXPRESSION_CL_CACHE.get();
        if (expressionCache == null) {
            expressionCache = new ConcurrentHashMap<String, Object>();
            EXPRESSION_CL_CACHE.put(expressionCache);
        }

        return expressionCache;
    }

}
