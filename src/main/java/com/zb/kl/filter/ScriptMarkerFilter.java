//package com.zb.kl.filter;
//
//import ch.qos.logback.classic.spi.ILoggingEvent;
//import ch.qos.logback.core.filter.Filter;
//import ch.qos.logback.core.spi.FilterReply;
//
///**
// * @date 2025/3/7 16:31
// * @author chenghuikang
// * @version 1.0
// * @description
// **/
//public class ScriptMarkerFilter extends Filter<ILoggingEvent> {
//    @Override
//    public FilterReply decide(ILoggingEvent event) {
//        if (event.getMarker()  != null && event.getMarker().contains("DT-SCRIPT-EXCEPTION"))  {
//            return FilterReply.ACCEPT;
//        }
//        return FilterReply.DENY;
//    }
//}