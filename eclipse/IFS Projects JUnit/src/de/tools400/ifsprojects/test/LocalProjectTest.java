/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.ifsprojects.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.junit.Test;

import de.tools400.ifsprojects.local.Deployment;
import de.tools400.ifsprojects.local.LocalProject;

public class LocalProjectTest {

    @Test
    public void testGetDefaultDeployDirectory() {

        assertEquals("/home/jsmith/.ifsprojects/builds/ifsptest", LocalProject.getDefaultDeployDirectory("/home/jsmith", "ifsptest"));
        assertEquals("/home/jsmith/.ifsprojects/builds/my_project_1.0-a",
            LocalProject.getDefaultDeployDirectory("/home/jsmith/", "my project#1.0-a"));
    }

    @Test
    public void testNormalizeDeployDirectory() {

        assertEquals("", LocalProject.normalizeDeployDirectory(null));
        assertEquals("", LocalProject.normalizeDeployDirectory("  "));
        assertEquals("/home/jsmith/builds/demo", LocalProject.normalizeDeployDirectory(" /home/jsmith/builds/demo/ "));
        assertNull(LocalProject.normalizeDeployDirectory("/"));
        assertNull(LocalProject.normalizeDeployDirectory("builds/demo"));
        assertNull(LocalProject.normalizeDeployDirectory("/home/jsmith/*"));
    }

    @Test
    public void testGetCcsid() {

        assertEquals(1208, Deployment.getCcsid("UTF-8"));
        assertEquals(1252, Deployment.getCcsid("Cp1252"));
        assertEquals(1252, Deployment.getCcsid("windows-1252"));
        assertEquals(819, Deployment.getCcsid("ISO-8859-1"));
        assertEquals(923, Deployment.getCcsid("ISO-8859-15"));
        assertEquals(367, Deployment.getCcsid("US-ASCII"));
        assertEquals(1208, Deployment.getCcsid("UTF-16"));
        assertEquals(1208, Deployment.getCcsid("unknown"));
        assertEquals(1208, Deployment.getCcsid(null));
    }

    @Test
    public void testRenameConnection() throws Exception {

        IProject project = createProject("Demo 1.0", "MYLIB");

        LocalProject.renameConnection(project, "Demo 1.0", "Demo 2.0");

        assertEquals("Demo 2.0", LocalProject.getConnectionName(project));
        assertSettings(project, "Demo 2.0", "MYLIB");
        assertSettings(project, "Demo 1.0", null);
    }

    @Test
    public void testRenameConnection_otherConnection() throws Exception {

        // The project is built on another connection, but has been built on the
        // renamed one before.
        IProject project = createProject("Test", "TESTLIB");
        setSettings(project, "Demo 1.0", "MYLIB");
        LocalProject.configure(project, "Test", "/home/jsmith/TESTLIB");

        LocalProject.renameConnection(project, "Demo 1.0", "Demo 2.0");

        assertEquals("Test", LocalProject.getConnectionName(project));
        assertSettings(project, "Test", "TESTLIB");
        assertSettings(project, "Demo 2.0", "MYLIB");
    }

    @Test
    public void testRenameConnection_noSettings() throws Exception {

        IProject project = createProject("Test", "TESTLIB");

        LocalProject.renameConnection(project, "Demo 1.0", "Demo 2.0");

        assertEquals("Test", LocalProject.getConnectionName(project));
        assertSettings(project, "Test", "TESTLIB");
        assertSettings(project, "Demo 2.0", null);
    }

    private static void setSettings(IProject aProject, String aConnectionName, String aLibrary) throws Exception {
        LocalProject.configure(aProject, aConnectionName, "/home/jsmith/" + aLibrary);
        LocalProject.setEnvironmentVariables(aProject, aConnectionName, Collections.singletonMap("APPLIB", aLibrary));
        LocalProject.setExportSettings(aProject, aConnectionName, Collections.singletonMap("library", aLibrary));
    }

    private static void assertSettings(IProject aProject, String aConnectionName, String aLibrary) {

        Map<String, String> none = Collections.emptyMap();

        assertEquals(aLibrary == null ? null : "/home/jsmith/" + aLibrary, LocalProject.getDeployDirectory(aProject, aConnectionName));
        assertEquals(aLibrary == null ? none : Collections.singletonMap("APPLIB", aLibrary),
            LocalProject.getEnvironmentVariables(aProject, aConnectionName));
        assertEquals(aLibrary == null ? none : Collections.singletonMap("library", aLibrary),
            LocalProject.getExportSettings(aProject, aConnectionName));
    }

    /**
     * Creates a project, that keeps its persistent properties in memory.
     */
    private static IProject createProject(String aConnectionName, String aLibrary) throws Exception {

        final Map<Object, Object> properties = new HashMap<>();
        IProject project = (IProject)Proxy.newProxyInstance(LocalProjectTest.class.getClassLoader(), new Class<?>[] { IProject.class },
            new InvocationHandler() {
                public Object invoke(Object aProxy, Method aMethod, Object[] anArguments) {
                    if ("getPersistentProperty".equals(aMethod.getName())) {
                        return properties.get(anArguments[0]);
                    }
                    if ("setPersistentProperty".equals(aMethod.getName())) {
                        properties.put(anArguments[0], anArguments[1]);
                        return null;
                    }
                    throw new UnsupportedOperationException(aMethod.getName());
                }
            });

        setSettings(project, aConnectionName, aLibrary);

        return project;
    }
}
