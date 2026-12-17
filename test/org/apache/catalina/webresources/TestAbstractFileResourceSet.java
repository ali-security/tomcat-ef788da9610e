/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.apache.catalina.webresources;

import java.lang.reflect.Method;

import org.junit.Assert;
import org.junit.Test;

public class TestAbstractFileResourceSet {

    /*
     * On Windows, File.getCanonicalPath() behaves unexpectedly for some file
     * names that include ':' (e.g. NTFS alternate data streams such as
     * "::$DATA") when the file is located on a network share. That can be
     * used to bypass security constraints or to obtain the source code of a
     * JSP. Such names must be rejected before the canonical path is obtained.
     */
    @Test
    public void testInvalidWindowsFilenameColon() throws Exception {
        doTestInvalidWindowsFilename("/index.jsp::$DATA", true);
        doTestInvalidWindowsFilename("/index.jsp:", true);
        doTestInvalidWindowsFilename("/WEB-INF/web.xml::$DATA", true);
        doTestInvalidWindowsFilename("/WEB-INF:/web.xml", true);
        doTestInvalidWindowsFilename("/a:b", true);
    }


    @Test
    public void testInvalidWindowsFilenameExisting() throws Exception {
        doTestInvalidWindowsFilename("/index.jsp\"", true);
        doTestInvalidWindowsFilename("/index.jsp<", true);
        doTestInvalidWindowsFilename("/index.jsp>", true);
        doTestInvalidWindowsFilename("/index.jsp ", true);
    }


    @Test
    public void testValidWindowsFilename() throws Exception {
        doTestInvalidWindowsFilename("", false);
        doTestInvalidWindowsFilename("/index.jsp", false);
        doTestInvalidWindowsFilename("/WEB-INF/web.xml", false);
        doTestInvalidWindowsFilename("/a b.txt", false);
    }


    private void doTestInvalidWindowsFilename(String name, boolean expected) throws Exception {
        AbstractFileResourceSet resourceSet = new DirResourceSet();
        Method m = AbstractFileResourceSet.class.getDeclaredMethod(
                "isInvalidWindowsFilename", String.class);
        m.setAccessible(true);
        Boolean result = (Boolean) m.invoke(resourceSet, name);
        Assert.assertEquals("[" + name + "]", Boolean.valueOf(expected), result);
    }
}
