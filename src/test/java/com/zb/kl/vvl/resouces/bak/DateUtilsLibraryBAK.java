package com.zb.kl.vvl.resouces.bak;

import com.zb.kl.kldtskeleton.handlers.DSLConverter;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.types.basictypes.BasicDatetime;
import com.zb.kl.kldtmetadata.types.basictypes.BasicDouble;
import com.zb.kl.kldtmetadata.types.basictypes.BasicString;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;
import org.joda.time.format.ISODateTimeFormat;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;

public final class DateUtilsLibraryBAK {

    private DateUtilsLibraryBAK() {
    }

    public static Object difference(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {

        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addSeconds");
        }

        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue1 = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDatetime dateValue2 = (BasicDatetime) DataType.convertToPrimitive(args[1], DataType.DATETIME);
        return dateValue1.getValue().getMillis() - dateValue2.getValue().getMillis();
    }

    public static Object getOffset(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in getOffset");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return Integer.valueOf(DateTimeZone.getDefault().getOffset(dateValue.getValue().getMillis()));
    }

    public static Object addMilliseconds(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMilliseconds");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMillis(amount.getValue().intValue()));
    }

    public static Object addSeconds(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addSeconds");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusSeconds(amount.getValue().intValue()));
    }

    public static Object addMinutes(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMinutes");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMinutes(amount.getValue().intValue()));
    }

    public static Object addHours(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in dateAddHours");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusHours(amount.getValue().intValue()));
    }

    public static Object addDays(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addDays");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusDays(amount.getValue().intValue()));
    }

    public static Object addMonths(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMonths");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMonths(amount.getValue().intValue()));
    }

    public static Object addYears(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addYears");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusYears(amount.getValue().intValue()));
    }

    public static Object dayOfWeek(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in dayOfWeek");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return dateValue.getValue().getDayOfWeek();
    }

    public static Object dayOfYear(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in dayOfYear");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return dateValue.getValue().getDayOfYear();
    }

    public static Object dateMin(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        DateTime result = null;
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addHours");
        }
        DSLConverter.convertValues(args, thisObj);
        DateTime dateValue1 = null;
        DateTime dateValue2 = null;
        if (args[0] != null) {
            dateValue1 = BasicDatetime.convertFromObject(args[0]).getValue();
        }
        if (args[1] != null) {
            dateValue2 = BasicDatetime.convertFromObject(args[1]).getValue();
        }
        if (dateValue1 == null) {
            result = dateValue2;
        } else if (dateValue2 == null) {
            result = dateValue1;
        } else if (dateValue1.getMillis() < dateValue2.getMillis()) {
            result = dateValue1;
        } else {
            result = dateValue2;
        }

        return convertDate(cx, thisObj, result);
    }

    public static Object dateMax(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        DateTime result = null;
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addHours");
        }
        DSLConverter.convertValues(args, thisObj);
        DateTime dateValue1 = null;
        DateTime dateValue2 = null;
        if (args[0] != null) {
//      dateValue1 = (DateTime) DataType.convertToObject(args[0], DataType.DATETIME);
            dateValue1 = BasicDatetime.convertFromObject(args[0]).getValue();
        }
        if (args[1] != null) {
//      dateValue2 = (DateTime) DataType.convertToObject(args[1], DataType.DATETIME);
            dateValue2 = BasicDatetime.convertFromObject(args[1]).getValue();
        }

        if (dateValue1 == null) {
            result = dateValue2;
        } else if (dateValue2 == null) {
            result = dateValue1;
        } else if (dateValue1.getMillis() > dateValue2.getMillis()) {
            result = dateValue1;
        } else {
            result = dateValue2;
        }
        return convertDate(cx, thisObj, result);
    }

    public static Object format(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in format");
        }
        DSLConverter.convertValues(args, thisObj);
        if (args[0] == null) {
            return "";
        }
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicString format = (BasicString) DataType.convertToPrimitive(args[1], DataType.STRING);
        final DateTimeFormatter formatter = DateTimeFormat.forPattern(format.getValue());
        return formatter.print(dateValue.getValue());
    }

    public static Object parseDate(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in parseDate");
        }
        DSLConverter.convertValues(args, thisObj);
        if (args[0] == null) {
            return null;
        }
        final String stringDateValue = args[0].toString();
        if (stringDateValue.length() == 0) {
            return null;
        }
        final String format = args[1].toString();
        final DateTimeFormatter formatter = DateTimeFormat.forPattern(format);
        final DateTime result = formatter.parseDateTime(stringDateValue);
        return convertDate(cx, thisObj, result);
    }

    public static Object formatISO(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in formatISO");
        }
        DSLConverter.convertValues(args, thisObj);
        if (args[0] == null) {
            return "";
        }
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        DateTimeFormatter fmtPrint = ISODateTimeFormat.dateTime();
        return fmtPrint.print(dateValue.getValue());
    }

    public static Object parseDateISO(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in parseDateISO");
        }
        DSLConverter.convertValues(args, thisObj);
        if (args[0] == null) {
            return null;
        }
        final String stringDateValue = args[0].toString();
        if (stringDateValue.length() == 0) {
            return null;
        }
        DateTimeFormatter fmtParse = ISODateTimeFormat.dateTimeParser();
        final DateTime result = fmtParse.parseDateTime(stringDateValue);
        return convertDate(cx, thisObj, result);
    }

    public static Object convertDate(final Context cx, final Scriptable scope, final DateTime date) {

        if (date == null) {
            return null;
        }
        final Object[] args = {Long.valueOf(date.getMillis())};
        return cx.newObject(scope, "Date", args);
    }
}
