package com.zb.kl.functions;


import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.codec.Base64Encoder;
import cn.hutool.core.util.RandomUtil;
import com.zb.kl.handlers.ValueConverter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunction;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionLibrary;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLScriptFunctionResult;
import com.zb.kl.kldtmetadata.types.DataType;
import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.NativeObject;
import org.mozilla.javascript.Scriptable;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;


@KLScriptFunctionLibrary(name = "EncryptionUtils", description = "Encryption utils library.")
public final class EncryptionUtilsLibrary {

    private static final String ENCODE_DELIMETER = ":";

    //TODO To pass the code check
//    private static final String INTERNAL_IMAGE = "787878b5c4d1b2c3ef870101014839592838acedefg23487123198fe";

    private static byte[] INTERNAL_ENCRYPTION_KEY;

    private EncryptionUtilsLibrary() {
        try {
            INTERNAL_ENCRYPTION_KEY = generateKey(128);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    public static byte[] generateKey(int length) throws NoSuchAlgorithmException {

        SecureRandom secureRandom = new SecureRandom();
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
        keyGenerator.init(length, secureRandom);
        return keyGenerator.generateKey().getEncoded();
    }

    @KLScriptFunction(
            description = "Encrypt a string.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Encrypted value.",
                    dataType = DataType.STRING
            )
    )
    public static Object encryptString(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in encryptString");
        }
        if (args[0] == null) {
            return null;
        }

        return encrypt(args[0].toString());
    }

    public static String encrypt(String data) throws Exception {
        String randomString = RandomUtil.randomString(16);
        return encrypt(randomString, data);
//        return encrypt(INTERNAL_IMAGE, data);
    }

    public static String encrypt(String Salt, String data) throws Exception {

        byte[] encryptedBytes = null;
        try {
            byte[] SaltBytes = getImagePK(Salt);
            byte[] iv = getImageIV(Salt);
            encryptedBytes = cipherData(SaltBytes, iv, data.getBytes(StandardCharsets.UTF_8), true);
        } catch (Exception e) {

            throw new Exception("Encrypt ERROR: " + e.getMessage(), e);
        }

        return Base64Encoder.encode(encryptedBytes);
    }

    public static byte[] encrypt(byte[] SaltBytes, byte[] dataBytes) throws Exception {
        byte[] encodedData;
        byte[] ivBytes = new byte[16];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(ivBytes);
        byte[] encryptedBytes = cipherData(SaltBytes, ivBytes, dataBytes, true);
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            outputStream.write(ivBytes);
            outputStream.write(encryptedBytes);
            encodedData = outputStream.toByteArray();
        }
        return encodedData;
    }


    private static byte[] getImagePK(String Salt) throws UnsupportedEncodingException {
        byte[] pkb = new byte[16];
        byte[] buffer = Base64Encoder.encode(Salt).getBytes();
        int offset = buffer.length - 16;
        System.arraycopy(buffer, offset + 0, pkb, 0, 16);
        return pkb;
    }

    private static byte[] getImageIV(String Salt) throws UnsupportedEncodingException {
        byte[] ivb = new byte[16];
        byte[] buffer = Base64Encoder.encode(Salt).getBytes();
        System.arraycopy(buffer, 0, ivb, 0, 16);
        return ivb;
    }

    public static Object encryptPropertyValue(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in encryptPropertyValue");
        }
        if (args[0] == null) {
            return null;
        }

        return encode(args[0].toString(), StandardCharsets.UTF_8);
    }

    public static String encode(String value, Charset charset) throws Exception {

        if (null == value || null == charset) {
            throw new IllegalArgumentException("Parameters cannot be null");
        }

        byte[] iv = new byte[16];
        SecureRandom secureRandom = new SecureRandom();
        secureRandom.nextBytes(iv);
        byte[] encryptedData = cipherData(INTERNAL_ENCRYPTION_KEY, iv, value.getBytes(charset), true);

        return Base64Encoder.encode(encryptedData);
    }

    public static byte[] decrypt(byte[] SaltBytes, byte[] dataBytes) throws Exception {

        byte[] ivBytes = Arrays.copyOfRange(dataBytes, 0, 16);
        byte[] encryptedBytes = Arrays.copyOfRange(dataBytes, 16, dataBytes.length);

        byte[] decryptedBytes = cipherData(SaltBytes, ivBytes, encryptedBytes, false);

        return decryptedBytes;
    }

    private static byte[] cipherData(byte[] Salt, byte[] iv, byte[] data, boolean forEncryption) throws Exception {

        byte[] result = null;
        try {

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding", "SunJCE");
            SecretKeySpec secret = new SecretKeySpec(Salt, "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            if (forEncryption) {
                cipher.init(1, secret, ivSpec);
            } else {
                cipher.init(2, secret, ivSpec);
            }
            int minSize = cipher.getOutputSize(data.length);
            byte[] outBuf = new byte[minSize];
            int length1 = cipher.update(data, 0, data.length, outBuf, 0);
            int length2 = cipher.doFinal(outBuf, length1);
            int actualLength = length1 + length2;
            result = new byte[actualLength];
            System.arraycopy(outBuf, 0, result, 0, result.length);
        } catch (Exception e) {
            String mode = forEncryption ? "encrypting" : "decrypting";
            String errorMsg = String.format("error %s secure bytes: %s", mode, e.getMessage());
            throw new Exception(errorMsg, e);
        }

        return result;
    }

    @KLScriptFunction(
            description = "Encrypt a string with a user provided salt.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "slat",
                            description = "Encryption salt (56 hex chars).",
                            dataType = DataType.STRING
                    ),
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Encrypted value.",
                    dataType = DataType.STRING
            )
    )
    public static Object encryptStringWithSalt(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in encryptStringWithSalt");
        }
        if (args[0] == null) {
            return null;
        }
        if (args[1] == null) {
            return null;
        }
//    StringUtilities.validateHexString(args[0].toString(), 56);
        return encrypt(args[0].toString(), args[1].toString());
    }

    @KLScriptFunction(
            description = "Decrypt a string with a user provided salt.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "salt",
                            description = "Encryption salt (56 hex chars).",
                            dataType = DataType.STRING
                    ),
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Encrypted value.",
                    dataType = DataType.STRING
            )
    )
    public static Object decryptStringWithSalt(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 2) {
            throw new Exception("Invalid Number of Arguments in decryptStringWithSalt");
        }
        if (args[0] == null) {
            return null;
        }
        if (args[1] == null) {
            return null;
        }
//    StringUtilities.validateHexString(args[0].toString(), 56);
        return decrypt(args[0].toString(), args[1].toString());
    }

    public static String decrypt(String Salt, String data) throws Exception {
        byte[] SaltBytes = getImagePK(Salt);
        byte[] iv = getImageIV(Salt);
        byte[] decryptedBytes = cipherData(SaltBytes, iv, Base64Decoder.decode(data), false);
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    @KLScriptFunction(
            description = "Base 64 encode a string.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Encoded value.",
                    dataType = DataType.STRING
            )
    )
    public static Object base64EncodeString(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in base64EncodeString");
        }
        if (args[0] == null) {
            return null;
        }
        return Base64Encoder.encode(args[0].toString());
    }

    @KLScriptFunction(
            description = "Base 64 decode a string.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Decoded value.",
                    dataType = DataType.STRING
            )
    )
    public static Object base64DecodeString(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in base64DecodeString");
        }
        if (args[0] == null) {
            return null;
        }
        return Base64Decoder.decode(args[0].toString());
    }

    @KLScriptFunction(
            description = "Base 64 encode bytes.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "Array value.",
                            dataType = DataType.JSON
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Encoded value.",
                    dataType = DataType.STRING
            )
    )
    public static Object base64EncodeBytes(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in base64EncodeBytes");
        }
        if (args[0] == null) {
            return null;
        }
        if (!(args[0] instanceof NativeObject)) {
            throw new Exception("Invalid Argument Type (not a JSON object) in base64EncodeBytes");
        }
        JSONObject jsonObject = ValueConverter.nativeObjectToJSON((NativeObject) args[0], thisObj);
        JSONArray array = jsonObject.optJSONArray("array");
        if (array == null) {
            throw new Exception("Invalid Argument Type (no array member found in the JSON object) in base64EncodeBytes");
        }
        int nItems = array.length();
        byte[] bytes = new byte[nItems];
        try {
            for (int i = 0; i < nItems; ++i) {
                Integer value = array.getInt(i);
                bytes[i] = Byte.valueOf(value.toString());
            }
        } catch (Exception ex) {
            throw new Exception("Unable to convert array members into byte values in base64EncodeBytes");
        }
        return Base64Encoder.encode(bytes);
    }

    @KLScriptFunction(
            description = "Base 64 decode a string into a byte array.",
            parameters = {
                    @KLScriptFunctionParameter(
                            name = "value",
                            description = "String value.",
                            dataType = DataType.STRING
                    )
            },
            result = @KLScriptFunctionResult(
                    description = "Decoded value as JSON array.",
                    dataType = DataType.JSON
            )
    )
    public static Object base64DecodeBytes(Context cx, Scriptable thisObj, Object[] args, Function funObj) throws Exception {
        if (args.length != 1) {
            throw new Exception("Invalid Number of Arguments in base64DecodeBytes");
        }
        if (args[0] == null) {
            return null;
        }
        byte[] bytes = Base64Decoder.decode(args[0].toString());
        JSONObject jsonObject = JSONUtilities.createJSON();
        JSONArray jsonArray = JSONUtilities.createJSONArray();
        jsonObject.put("array", jsonArray);
        for (int i = 0; i < bytes.length; ++i) {
            jsonArray.put(bytes[i]);
        }
        return jsonObject;
    }
}
