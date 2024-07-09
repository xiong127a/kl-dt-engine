package com.zb.kl.resource;


import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.codec.Base64Encoder;
import com.zb.kl.functions.EncryptionUtilsLibrary;
import com.zb.kl.kldtmetadata.metadata.annotations.KLResources;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceDefinition;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceParameter;
import com.zb.kl.kldtmetadata.metadata.annotations.KLServiceResult;
import com.zb.kl.kldtskeleton.skeleton.ResourceModel;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@KLResources(name = "EncryptionServices", description = "Encryption-related system services")
public class EncryptionServices extends ResourceModel {

    private static final Logger LOG = LoggerFactory.getLogger(EncryptionServices.class);
    private static final Integer[] SUPPORTED_KEY_SIZE;

    static {
        SUPPORTED_KEY_SIZE = new Integer[]{128, 192, 256};
    }

    @KLServiceDefinition(name = "encrypt", description = "Returns an encrypted password")
    @KLServiceResult(name = "result", description = "Encrypted data", dataType = "STRING")
    public String encrypt(@KLServiceParameter(name = "data", description = "Data to encrypt", dataType = "STRING") final String data) throws Exception {

        return EncryptionUtilsLibrary.encrypt(data);
    }

    @KLServiceDefinition(name = "encryptPropertyValue", description = "Returns an encrypted property value")
    @KLServiceResult(name = "result", description = "Encrypted data", dataType = "STRING")
    public String encryptPropertyValue(@KLServiceParameter(name = "data", description = "Data to encrypt", dataType = "STRING") final String data) throws Exception {

        return EncryptionUtilsLibrary.encode(data, StandardCharsets.UTF_8);
    }

    @KLServiceDefinition(name = "generateKey", description = "Returns a Base64 encoded AES encryption key. Supports AES key sizes, i.e. 128, 192 or 256 bits")
    @KLServiceResult(name = "key", description = "Base64 encoded key", dataType = "STRING")
    public String generateKey(@KLServiceParameter(name = "size", description = "Size of the key to be generated in bits. Supported key sizes are 128, 192 and 256 bits", dataType = "INT") final Integer size) throws Exception {

        final byte[] kb = EncryptionUtilsLibrary.generateKey(size);
        return Base64Encoder.encode(kb);
    }

    @KLServiceDefinition(name = "encryptWithCustomKey", description = "Returns an encrypted string using a Base64 encoded key with AES 128 supported key lengths; 128, 192 or 256 bits")
    @KLServiceResult(name = "result", description = "Encrypted data", dataType = "STRING")
    public String encryptWithCustomKey(@KLServiceParameter(name = "key", description = "Based64 encoded key with key size of 128, 192 or 256 bits", dataType = "STRING") final String key, @KLServiceParameter(name = "data", description = "Plain text data to encrypt", dataType = "STRING") final String data) throws Exception {

        validateKeyAndData(key, data);
        byte[] keyBytes = this.getKeyBytes(key);
        byte[] dataBytes = data.getBytes(StandardCharsets.UTF_8);
        byte[] encryptedData = EncryptionUtilsLibrary.encrypt(keyBytes, dataBytes);

        return Base64Encoder.encode(encryptedData);
    }

    @KLServiceDefinition(name = "decryptWithCustomKey", description = "Returns decrypted data using the Base64 encoded key with valid sizes; 128, 192 or 256 bits")
    @KLServiceResult(name = "result", description = "Decrypted data", dataType = "STRING")
    public String decryptWithCustomKey(@KLServiceParameter(name = "key", description = "Based64 encoded key with sizes of 128, 192 or 256 bits", dataType = "STRING") final String key, @KLServiceParameter(name = "encryptedData", description = "Data encrypted using Dt EncryptWithCustomKey com.zb.kl.kldtcommons.service", dataType = "STRING") final String encryptedData) throws Exception {

        this.validateKeyAndData(key, encryptedData);
        final byte[] keyBytes = this.getKeyBytes(key);
        final byte[] dataBytes = this.getDataBytes(encryptedData);
        final byte[] decryptedBytes = EncryptionUtilsLibrary.decrypt(keyBytes, dataBytes);
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    private void validateKeyAndData(final String key, final String data) {

        if (StringUtils.isEmpty(key)) {
            throw new RuntimeException("Encryption key cannot be empty or null");
        }

        if (StringUtils.isEmpty(data)) {
            throw new RuntimeException("Data to encrypt/decrypt cannot be empty or null");
        }
    }

    private byte[] getKeyBytes(final String key) {

        if (StringUtils.isEmpty(key)) {
            throw new RuntimeException("Encryption key cannot be empty or null");
        }

        final byte[] kb = Base64Decoder.decode(key);
        if (!Arrays.asList(EncryptionServices.SUPPORTED_KEY_SIZE).contains(8 * kb.length)) {
            throw new RuntimeException("Invalid key size; it shall be 128, 192 or 256 bits");
        }

        return kb;
    }

    private byte[] getDataBytes(final String data) {

        if (StringUtils.isEmpty(data)) {
            throw new RuntimeException("Data cannot be empty or null");
        }


        return Base64Decoder.decode(data);
    }

}
