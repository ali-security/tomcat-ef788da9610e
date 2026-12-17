/*
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to You under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.coyote.http2;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Set;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import javax.net.SocketFactory;

import org.junit.Assert;
import org.junit.Test;

import org.apache.tomcat.util.modeler.Registry;

/**
 * Tests for HTTP/2 connections made directly with prior knowledge (h2c without
 * an HTTP/1.1 upgrade).
 */
public class TestHttp2DirectConnection extends Http2TestBase {

    private static final int CONNECTION_COUNT = 20;

    private static final byte[] EMPTY_SETTINGS_FRAME =
        { 0x00, 0x00, 0x00, 0x04, 0x00, 0x00, 0x00, 0x00, 0x00 };


    /*
     * A direct h2c connection is first processed by an HTTP/1.1 processor
     * which detects the HTTP/2 connection preface. That HTTP/1.1 processor
     * must be released for re-use once the connection switches to HTTP/2.
     * If it is not, a new HTTP/1.1 processor is created (and registered) for
     * every direct connection and never released, leading to an
     * OutOfMemoryError if enough direct connections are made.
     */
    @Test
    public void testHttp11ProcessorReleasedOnDirectConnection() throws Exception {
        enableHttp2();
        configureAndStartWebApplication();

        for (int i = 0; i < CONNECTION_COUNT; i++) {
            doDirectConnection();
        }

        int count = getRequestProcessorCount();
        // Ensure the processors are being registered else this test is not
        // testing anything
        Assert.assertTrue("No request processors were registered", count > 0);
        Assert.assertTrue("[" + count + "] request processors registered for [" +
                CONNECTION_COUNT + "] direct HTTP/2 connections", count <= 2);
    }


    /*
     * Open a direct h2c connection, send the client connection preface and
     * wait for the server's initial SETTINGS frame which is only sent once the
     * connection has been handed over to the HTTP/2 processor.
     */
    private void doDirectConnection() throws IOException {
        Socket socket = SocketFactory.getDefault().createSocket("localhost", getPort());
        try {
            socket.setSoTimeout(30000);

            OutputStream os = socket.getOutputStream();
            os.write(Http2Parser.CLIENT_PREFACE_START);
            os.write(EMPTY_SETTINGS_FRAME);
            os.flush();

            InputStream is = socket.getInputStream();
            byte[] frameHeader = new byte[9];
            int read = 0;
            while (read < frameHeader.length) {
                int thisRead = is.read(frameHeader, read, frameHeader.length - read);
                if (thisRead == -1) {
                    Assert.fail("Connection closed before HTTP/2 SETTINGS frame was received");
                }
                read += thisRead;
            }
            Assert.assertEquals(FrameType.SETTINGS.getIdByte(), frameHeader[3]);
            Assert.assertEquals(0, ByteUtil.get31Bits(frameHeader, 5));
        } finally {
            socket.close();
        }
    }


    private static int getRequestProcessorCount() throws Exception {
        MBeanServer mbeanServer = Registry.getRegistry(null, null).getMBeanServer();
        Set<ObjectName> onames =
                mbeanServer.queryNames(new ObjectName("*:type=RequestProcessor,*"), null);
        return onames.size();
    }
}
