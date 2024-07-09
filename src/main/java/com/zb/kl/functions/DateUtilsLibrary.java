package com.zb.kl.functions;

import com.zb.kl.handlers.DSLConverter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunction;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionLibrary;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionResult;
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

@KLScriptFunctionLibrary(name = "DateUtils", description = "Date utils library.")
public final class DateUtilsLibrary {

    private DateUtilsLibrary() {
    }

    @KLScriptFunction(
            description = "Calculate the difference between two dates.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "date1",
                            description = "First date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "date2",
                            description = "Second date value.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Difference in milliseconds (date1 - date2).",
                    dataType = DataType.DOUBLE
            )
    )
    public static Object difference(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {

        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addSeconds");
        }

        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue1 = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDatetime dateValue2 = (BasicDatetime) DataType.convertToPrimitive(args[1], DataType.DATETIME);
        return dateValue1.getValue().getMillis() - dateValue2.getValue().getMillis();
    }

    @KLScriptFunction(
            description = "Gets the millisecond offset to add to UTC to get local time.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value to offset.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Offset in milliseconds.",
                    dataType = DataType.INT
            )
    )
    public static Object getOffset(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in getOffset");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return Integer.valueOf(DateTimeZone.getDefault().getOffset(dateValue.getValue().getMillis()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of milliseconds to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addMilliseconds(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMilliseconds");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMillis(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of seconds to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addSeconds(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addSeconds");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusSeconds(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of minutes to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addMinutes(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMinutes");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMinutes(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of hours to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addHours(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in dateAddHours");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusHours(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of days to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addDays(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addDays");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusDays(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of months to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addMonths(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addMonths");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusMonths(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Add (or subtract) a specified number of years to a date value.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "amount",
                            description = "Amount to add.",
                            dataType = DataType.DOUBLE
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Calculated date value.",
                    dataType = DataType.STRING
            )
    )
    public static Object addYears(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in addYears");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        final BasicDouble amount = (BasicDouble) DataType.convertToPrimitive(args[1], DataType.DOUBLE);
        return convertDate(cx, thisObj, dateValue.getValue().plusYears(amount.getValue().intValue()));
    }

    @KLScriptFunction(
            description = "Get the day of week for a given date (Monday = 1, Sunday = 7).",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Day of week.",
                    dataType = DataType.DOUBLE
            )
    )
    public static Object dayOfWeek(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in dayOfWeek");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return dateValue.getValue().getDayOfWeek();
    }

    @KLScriptFunction(
            description = "Get the day of the year (0-366) for a given date.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Day of year.",
                    dataType = DataType.DOUBLE
            )
    )
    public static Object dayOfYear(final Context cx, final Scriptable thisObj, final Object[] args, final Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in dayOfYear");
        }
        DSLConverter.convertValues(args, thisObj);
        final BasicDatetime dateValue = (BasicDatetime) DataType.convertToPrimitive(args[0], DataType.DATETIME);
        return dateValue.getValue().getDayOfYear();
    }

    @KLScriptFunction(
            description = "Calculate the minimum of two dates.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "date1",
                            description = "First date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "date2",
                            description = "Second date value.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Minimum value of the two dates.",
                    dataType = DataType.DOUBLE
            )
    )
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

    @KLScriptFunction(
            description = "Calculate the maximum of two dates.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "date1",
                            description = "First date value.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "date2",
                            description = "Second date value.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Maximum value of the two dates.",
                    dataType = DataType.DOUBLE
            )
    )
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

    @KLScriptFunction(
            description = "Format a date using a specific format.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value to format.",
                            dataType = DataType.DATETIME
                    ),
                    @KLScriptFunctionParameter(
                            name = "dateFormat",
                            description = "Date format.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Formatted date.",
                    dataType = DataType.STRING
            )
    )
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

    @KLScriptFunction(
            description = "Parse a date using a specific format.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "stringDate",
                            description = "String value to parse.",
                            dataType = DataType.STRING
                    ),
                    @KLScriptFunctionParameter(
                            name = "dateFormat",
                            description = "Date format.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Parsed date value.",
                    dataType = DataType.DATETIME
            )
    )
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

    @KLScriptFunction(
            description = "Format a date using the ISO format.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "dateValue",
                            description = "Date value to format.",
                            dataType = DataType.DATETIME
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Formatted date.",
                    dataType = DataType.STRING
            )
    )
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

    @KLScriptFunction(
            description = "Parse a date using the ISO format.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "stringDate",
                            description = "String value to parse.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Parsed date value.",
                    dataType = DataType.DATETIME
            )
    )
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
