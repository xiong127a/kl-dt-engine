package com.zb.kl.ignite;

import com.zb.kl.TestApplication;
import lombok.extern.slf4j.Slf4j;
import org.apache.ignite.Ignite;
import org.apache.ignite.IgniteMessaging;
import org.apache.ignite.Ignition;
import org.junit.Test;

import jakarta.annotation.Resource;

/**
 * @date 2024/8/14 15:50
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
@Slf4j
public class IgniteMessageTest extends TestApplication {
    @Resource
    private Ignite ignite;

    @Test
    public void example() {
        Ignite ignite = Ignition.ignite();

        IgniteMessaging rmtMsg = ignite.message(ignite.cluster().forRemotes());

        // Add listener for ordered messages on all remote nodes.
        rmtMsg.remoteListen("MyOrderedTopic", (nodeId, msg) -> {
            System.out.println("Received ordered message [msg=" + msg + ", from=" + nodeId + ']');

            return true; // Return true to continue listening.
        });

        // Send ordered messages to remote nodes.
        for (int i = 0; i < 10; i++)
            rmtMsg.sendOrdered("MyOrderedTopic", Integer.toString(i), 0);
    }

    @Test
    public void localMessage() {
        IgniteMessaging localMessage = ignite.message();

        localMessage.localListen("LocalOrderTopic", (uuid, o) -> {
            log.info("Received order message [msg={}, from nodeId={}]", o, uuid);

            return true;
        });

        localMessage.localListen("LocalOrderTopic", (uuid, o) -> {
            log.info("LocalListen2 Received order message [msg={}, from nodeId={}]", o, uuid);

            return true;
        });

        for (int i = 0; i < 5; i++) {
            localMessage.sendOrdered("LocalOrderTopic", i, 0);
        }
    }
}
