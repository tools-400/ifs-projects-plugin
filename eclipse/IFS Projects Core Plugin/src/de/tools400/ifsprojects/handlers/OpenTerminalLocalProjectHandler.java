/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.ifsprojects.handlers;

import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.rse.core.model.IHost;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.handlers.HandlerUtil;

import com.ibm.as400.access.AS400;

import de.tools400.ifsprojects.ibmi.PaseCommands;
import de.tools400.ifsprojects.local.LocalProject;
import de.tools400.ifsprojects.rse.RseTerminalRequests;
import de.tools400.ifsprojects.terminal.TerminalRequest;

/**
 * Opens a new SSH terminal in the deploy directory of the selected local IFS
 * project and exports the environment variables of the project, so that the
 * project can be built in the terminal, e.g. with <code>makei build</code>.
 */
public class OpenTerminalLocalProjectHandler extends AbstractTerminalHandler {

    public Object execute(ExecutionEvent anEvent) throws ExecutionException {

        Shell shell = HandlerUtil.getActiveShell(anEvent);

        LocalProject localProject = LocalProjectCommands.getLocalProject(shell, LocalProjectCommands.getSelectedProject(anEvent));
        if (localProject == null) {
            return null;
        }

        IHost host = LocalProjectCommands.getHost(shell, localProject);
        if (host == null) {
            return null;
        }

        AS400 system = ProjectCommands.getConnectedSystem(shell, host);
        if (system == null) {
            return null;
        }

        String directory = LocalProjectCommands.getDeployDirectory(shell, system, localProject);
        if (directory == null) {
            return null;
        }

        TerminalRequest.Builder builder = RseTerminalRequests.createBuilder(shell, host);
        if (builder == null) {
            return null;
        }

        builder.directory(directory);
        builder.command(PaseCommands.addExports(LocalProjectCommands.getEffectiveVariables(localProject), null));
        builder.forceNew(true);

        launch(shell, builder.build());

        return null;
    }
}
