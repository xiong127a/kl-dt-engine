package com.zb.kl.vvl.resouces.bak;

import org.apache.commons.codec.digest.DigestUtils;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.Enumeration;
import java.util.UUID;

public final class GeneralUtilsLibraryBAK {
    private GeneralUtilsLibraryBAK() {
    }

    public static Object md5(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {

        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in md5");
        }

        String dumpStr = args[0].toString();
        return DigestUtils.md5Hex(dumpStr);
    }

    public static Object uuid(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 0) {
            throw new Exception("Invalid Number of Arguments in uuid");
        }
        return UUID.randomUUID().toString();
    }

    public static Object sleep(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        int pauseValue = 0;
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in sleep.");
        }
        try {
            pauseValue = NumberFormat.getIntegerInstance().parse(args[0].toString()).intValue();
            if (pauseValue <= 0 || pauseValue >= 60000) {
                throw new Exception("Value Was Out of Range (1-60000 milliseconds)");
            }
            Thread.sleep(pauseValue);
        } catch (Exception e) {
            throw new Exception("Invalid Pause Value : " + e.getMessage());
        }
        return pauseValue;
    }

    public static Object getHostIPAddress(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in getHostIPAddress");
        }
        String address = "";
        final String hostName = args[0].toString();
        try {
            final InetAddress ipAddress = InetAddress.getByName(hostName);
            address = ipAddress.getHostAddress();
        } catch (Exception e) {
            throw new Exception("Unable To Retrieve Host Address For [" + hostName + "] " + e.getMessage());
        }
        return address;
    }

    public static Object getAdapterIPAddress(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in getAdapterIPAddress");
        }
        String address = "";
        try {
            final Enumeration<NetworkInterface> nets = NetworkInterface.getNetworkInterfaces();
            for (final NetworkInterface netint : Collections.list(nets)) {
                if (netint.getDisplayName().equalsIgnoreCase(args[0].toString())) {
                    final Enumeration<InetAddress> inetAddresses = netint.getInetAddresses();
                    for (final InetAddress inetAddress : Collections.list(inetAddresses)) {
                        address = inetAddress.toString().substring(1);
                    }
                }
            }
        } catch (SocketException ex) {
        }

        return address;
    }

    public static Object formatNumber(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in formatNumber");
        }
        return new DecimalFormat(args[1].toString()).format(args[0]);
    }
}
