/*******************************************************************************
 * Copyright (c) 2026 Ericsson
 *
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0 which
 * accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/

package org.eclipse.tracecompass.incubator.internal.ftrace.core.analysis.function;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rebuilds the call stack of the threads from the samples given by the ftrace
 * "function" tracer.
 *
 * The function tracer only records the entry of the functions: each event has
 * the function that is called and the function that called it, but there is
 * no event when a function returns. Each event is thus used as a sample of
 * the stack of its thread: the callee is on top of its caller, and all the
 * functions that were above that caller have returned.
 *
 * @author Matthew Khouzam
 */
public final class FtraceFunctionSampler {

    private static final class Frame {
        private final Object fKey;
        private final String fName;

        private Frame(Object key, String name) {
            fKey = key;
            fName = name;
        }
    }

    private final Map<Long, List<Frame>> fStacks = new HashMap<>();

    /**
     * Add a sample for a thread, the functions are identified by their name
     *
     * @param tid
     *            The thread id
     * @param caller
     *            The name of the function that called the function
     * @param callee
     *            The name of the function that was called
     * @param pushed
     *            Output parameter, cleared then filled with the names of the
     *            functions to push on the stack, once the pops are done
     * @return The number of functions to pop from the stack of the thread
     */
    public int sample(long tid, String caller, String callee, List<String> pushed) {
        return sample(tid, caller, caller, callee, callee, pushed);
    }

    /**
     * Add a sample for a thread. The frames are matched by identity key, for
     * example the start address of the symbol, and not by name: different
     * functions can have the same name. The names are only used for display.
     *
     * @param tid
     *            The thread id
     * @param callerKey
     *            The identity of the function that called the function
     * @param callerName
     *            The name of the function that called the function
     * @param calleeKey
     *            The identity of the function that was called
     * @param calleeName
     *            The name of the function that was called
     * @param pushed
     *            Output parameter, cleared then filled with the names of the
     *            functions to push on the stack, once the pops are done
     * @return The number of functions to pop from the stack of the thread
     */
    public int sample(long tid, Object callerKey, String callerName, Object calleeKey, String calleeName, List<String> pushed) {
        pushed.clear();
        List<Frame> stack = fStacks.computeIfAbsent(tid, k -> new ArrayList<>());

        int callerIndex = -1;
        for (int i = stack.size() - 1; i >= 0; i--) {
            if (stack.get(i).fKey.equals(callerKey)) {
                callerIndex = i;
                break;
            }
        }
        int pops;
        if (callerIndex >= 0) {
            // Everything above the caller has returned
            pops = stack.size() - 1 - callerIndex;
        } else {
            // The caller is unknown, start over from it
            pops = stack.size();
            pushed.add(callerName);
        }
        stack.subList(stack.size() - pops, stack.size()).clear();
        if (callerIndex < 0) {
            stack.add(new Frame(callerKey, callerName));
        }
        stack.add(new Frame(calleeKey, calleeName));
        pushed.add(calleeName);
        return pops;
    }

    /**
     * Get the current stack of a thread, the bottom of the stack first
     *
     * @param tid
     *            The thread id
     * @return a copy of the stack, as function names
     */
    public List<String> getStack(long tid) {
        List<Frame> stack = fStacks.get(tid);
        List<String> names = new ArrayList<>();
        if (stack != null) {
            for (Frame frame : stack) {
                names.add(frame.fName);
            }
        }
        return names;
    }
}
