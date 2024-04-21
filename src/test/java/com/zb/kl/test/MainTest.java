package com.zb.kl.test;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * @date 2024/2/4 14:58
 * @author chenghuikang
 * @version 1.0
 * @description
 **/
public class MainTest {
    private static final String json = "{\"system\":[{\"digitalSystemConnParam\":{\"connectionParams\":{\"kafkaUrl\":\"192.168.5.169:9092,192.168.5.170:9092,192.168.5.171:9092\",\"systemKey\":\"d6ed2c7d43ef4ac0bab87c890343f616\",\"url\":\"http://192.168.1.214:39080\"},\"dbType\":\"NOAH\"},\"digitalSystemData\":{\"digitalSystemPath\":\"com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystem\",\"digitalSystemCode\":\"NOAH\",\"digitalSystemConnectionPath\":\"com.zb.kl.kldtcommons.digital_system.instance.noah.NoahDigitalSystemConnParam\"}}],\"aspect\":[{\"description\":\"\",\"id\":\"FlightPathAspectModel\",\"lastModifiedTimestamp\":0,\"modelType\":\"AspectModel\",\"name\":\"FlightPathAspectModel\",\"originType\":\"Builtin\",\"properties\":[{\"dataType\":\"STRING\",\"description\":\"flightId\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"flightId\",\"order\":0,\"sourceName\":\"FlightPathAspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"DOUBLE\",\"description\":\"longitude\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"longitude\",\"order\":0,\"sourceName\":\"FlightPathAspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"DOUBLE\",\"description\":\"latitude\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"latitude\",\"order\":0,\"sourceName\":\"FlightPathAspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"DOUBLE\",\"description\":\"height\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"height\",\"order\":0,\"sourceName\":\"FlightPathAspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"STRING\",\"description\":\"AspectModel name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"name\",\"order\":0,\"sourceName\":\"AspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"STRING\",\"description\":\"AspectModel display name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"displayName\",\"order\":0,\"sourceName\":\"AspectModel\",\"sourceType\":\"AspectModel\"},{\"dataType\":\"STRING\",\"description\":\"AspectModel description\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"description\",\"order\":0,\"sourceName\":\"AspectModel\",\"sourceType\":\"AspectModel\"}],\"serviceImplementations\":[{\"description\":\"Get STRING value for the specified property\",\"name\":\"GetStringPropertyValue\",\"processType\":\"java\"},{\"description\":\"Get the value of multiple specified properties\",\"name\":\"GetMultiPropertyValue\",\"processType\":\"java\"},{\"description\":\"Set current property value and timestamp for a property\",\"name\":\"SetPropertyValue\",\"processType\":\"java\"}],\"services\":[{\"description\":\"Get STRING value for the specified property\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"GetStringPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyName\",\"order\":0}],\"results\":{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}},{\"description\":\"Get the value of multiple specified properties\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"GetMultiPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Comma-separated property names, and blank for all properties\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyNames\",\"order\":0}],\"results\":{\"dataType\":\"DATASET\",\"description\":\"Property values\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}},{\"description\":\"Set current property value and timestamp for a property\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"SetPropertyValue\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"Property name\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"propertyName\",\"order\":0},{\"dataType\":\"LONG\",\"description\":\"Timestamp in milliseconds that defaults to the current time of the server\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"timestamp\",\"order\":0},{\"dataType\":\"STRING\",\"description\":\"Property value\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"value\",\"order\":0}],\"results\":{\"dataType\":\"NOTHING\",\"description\":\"result\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}}],\"showName\":\"FlightPathAspectModel\",\"skeleton\":\"com.zb.kl.kldtcommons.digital_system.instance.noah.test.FlightPathAspectModel\"}],\"twin\":{\"centre\":\"15\",\"code\":\"logger.info(thiz.name);\\r\\n\",\"description\":\"testFlightTest\",\"id\":\"d35ba53394f649ac85cf8d40611cbd13_15\",\"lastModifiedTimestamp\":1710742624840,\"modelType\":\"DigitalTwin\",\"name\":\"testFlight\",\"originType\":\"UserDef\",\"parentId\":\"DigitalTwin\",\"properties\":[{\"dataType\":\"ASPECT\",\"description\":\"flightPath\",\"extraInfoCollection\":{},\"extraInfos\":{},\"isLocalOnly\":false,\"isLogged\":false,\"isPersistent\":false,\"isPrivate\":false,\"isReadOnly\":false,\"name\":\"flightPath\",\"order\":0,\"showName\":\"flightPath\",\"sourceName\":\"testFlight\",\"sourceType\":\"DigitalTwin\"}],\"propertyBindings\":[{\"aspectId\":\"FlightPathAspectModel\",\"description\":\"flightPath\",\"digitalSystemID\":\"11\",\"name\":\"flightPath\",\"showName\":\"flightPath\"}],\"serviceImplementations\":[{\"description\":\"\",\"extraInfos\":{\"code\":\"result = \\\"Hello, \\\" + input;\"},\"name\":\"com.zb.kl.kldtcommons.service-1\",\"processType\":\"js\"}],\"services\":[{\"description\":\"\",\"id\":\"03aa4d8e363c41d5843bbf2048c31f53\",\"lastModifiedTimestamp\":0,\"modelType\":\"Unknown\",\"name\":\"com.zb.kl.kldtcommons.service-1\",\"originType\":\"UserDef\",\"parameters\":[{\"dataType\":\"STRING\",\"description\":\"\",\"extraInfoCollection\":{},\"extraInfos\":{\"request\":true,\"default\":\"kunlun\"},\"name\":\"input\",\"order\":0}],\"results\":{\"dataType\":\"STRING\",\"description\":\"\",\"extraInfoCollection\":{},\"extraInfos\":{},\"name\":\"result\",\"order\":0}}],\"showName\":\"testFlight\",\"version\":\"V1\"}}";

    public static void main(String[] args) throws Exception {
        ExecutorService executorService = Executors.newSingleThreadExecutor();

        executorService.execute(new TestRunnable());


        try {
//            executorService.shutdownNow();
            if (!executorService.awaitTermination(800, TimeUnit.MILLISECONDS)) {
                if (!executorService.isShutdown()) {
                    executorService.shutdownNow();
                }
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
        }

        System.out.println(executorService.isShutdown());
        System.out.println(executorService.isTerminated());
    }

    static class TestRunnable implements Runnable {

        @Override
        public void run() {
            try {
                for (int i = 0; i < 10000000; i++) {
                    System.out.println(i);
                    Thread.sleep(0);
                }
            } catch (InterruptedException e) {
                throw new RuntimeException();
            }
        }
    }

    private static void test1() throws IOException, ClassNotFoundException {
        String path = "C:\\Users\\lenovo\\Desktop\\digital-twin\\test\\test.txt";

        ObjectOutputStream objectOutputStream = new ObjectOutputStream(new FileOutputStream(path));

        objectOutputStream.writeObject(new Person("andy", 40));

        ObjectInputStream objectInputStream = new ObjectInputStream(new FileInputStream(path));
        Object o = objectInputStream.readObject();

        System.out.println(o);
    }
}

@NoArgsConstructor
@AllArgsConstructor
@Data
class Person implements Serializable {
    private String name;
    private Integer age;
}