package com.zb.kl.resource.utils;

import com.zb.kl.kldtmetadata.utils.JSONUtilities;
import com.zb.kl.kldtcommons.common.RESTAPIConstants;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.StatusLine;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.NTCredentials;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.*;
import org.apache.http.client.protocol.HttpClientContext;
import org.apache.http.conn.ssl.SSLConnectionSocketFactory;
import org.apache.http.conn.ssl.TrustSelfSignedStrategy;
import org.apache.http.cookie.Cookie;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.auth.BasicScheme;
import org.apache.http.impl.client.*;
import org.apache.http.ssl.SSLContextBuilder;
import org.apache.http.ssl.TrustStrategy;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLContext;
import java.io.*;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.util.Iterator;
import java.util.List;

//import org.apache.http.ProtocolVersion;
//import org.apache.http.auth.AuthScheme;
//import org.apache.http.auth.Credentials;
//import org.apache.http.client.AuthCache;
//import org.apache.http.client.CookieStore;
//import org.apache.http.client.CredentialsProvider;
//import org.apache.http.conn.socket.LayeredConnectionSocketFactory;
//import org.w3c.dom.Element;
//import org.xml.sax.EntityResolver;

public final class HttpUtilities {

    public static final String RESPONSE_STATUS = "responseStatus";
    public static final String REASON_PHRASE = "reasonPhrase";
    public static final String STATUS_CODE = "statusCode";
    public static final String PROTOCOL_VERSION = "protocolVersion";
    public static final String COOKIES_PROPERTY = "_cookies";
    public static final String HEADERS = "headers";
    public static final String ACCEPT_HEADER = "Accept";
    public static final String APPLICATION_JSON = "application/json";
    private static final Logger LOG = LoggerFactory.getLogger(HttpUtilities.class);


    private HttpUtilities() {
    }

    public static void enablePremptiveAuthentication(HttpClientContext context, String rawURL) throws MalformedURLException {

        URL url = new URL(rawURL);
        HttpHost targetHost = new HttpHost(url.getHost(), url.getPort(), url.getProtocol());
        BasicAuthCache authCache = new BasicAuthCache();
        BasicScheme basicAuth = new BasicScheme();
        authCache.put(targetHost, basicAuth);
        context.setAuthCache(authCache);
    }

    public static HttpClientContext createClientContext() {

        HttpClientContext context = HttpClientContext.create();
        context.setCookieStore(new BasicCookieStore());

        return context;
    }

    public static CloseableHttpClient createHttpClient(String username, String password, Boolean ignoreSSLErrors, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme, SSLContext sslContext) {

        try {

            if (null == timeout) {
                timeout = 60.0;
            }

            if (null == ignoreSSLErrors) {
                ignoreSSLErrors = false;
            }

            if (proxyScheme == null) {
                proxyScheme = "http";
            }

            int httpTimeout = timeout.intValue() * 1000;
            HttpClientBuilder clientBuilder = HttpClientBuilder.create();
            RequestConfig.Builder requestConfigBuilder = RequestConfig.custom().setConnectTimeout(httpTimeout).setSocketTimeout(httpTimeout);

            if (null == useProxy) {
                useProxy = false;
            }

            if (useProxy.booleanValue() && StringUtils.isNotEmpty(proxyHost) && proxyPort != null) {
                HttpHost proxy = new HttpHost(proxyHost, proxyPort.intValue(), proxyScheme);
                requestConfigBuilder.setProxy(proxy);
            }

            RequestConfig requestConfig = requestConfigBuilder.build();
            clientBuilder.setDefaultRequestConfig(requestConfig);

            if (null == sslContext && ignoreSSLErrors) {
                sslContext = createSslContext(null, null, null, null, ignoreSSLErrors);
            }
            if (null != sslContext) {
                HostnameVerifier verifier = null;
                if (ignoreSSLErrors) {
                    //verifier = new DefaultHostnameVerifier();
                    verifier = SSLConnectionSocketFactory.getDefaultHostnameVerifier();
                }
                SSLConnectionSocketFactory sslConnectionFactory = new SSLConnectionSocketFactory(sslContext, verifier);
                clientBuilder.setSSLSocketFactory(sslConnectionFactory);
            }

            if (username != null && password != null) {
                BasicCredentialsProvider credsProvider = new BasicCredentialsProvider();
                if (useNTLM != null && useNTLM.booleanValue()) {
                    if (workstation == null) {
                        workstation = "";
                    }
                    if (domain == null) {
                        domain = "";
                    }
                    credsProvider.setCredentials(AuthScope.ANY, new NTCredentials(username, password, workstation, domain));
                } else {
                    credsProvider.setCredentials(AuthScope.ANY, new UsernamePasswordCredentials(username, password));
                }
                clientBuilder.setDefaultCredentialsProvider(credsProvider);
            }
            CloseableHttpClient client = clientBuilder.build();
            return client;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }


    public static CloseableHttpClient createHttpClient(String username, String password, Boolean ignoreSSLErrors, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) {
        return createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme, null);
    }

    public static SSLContext createSslContext(String keyStorePath, String keyStorePassword, String trustStorePath, String trustStorePassword, Boolean ignoreSSLErrors) throws Exception {
        SSLContextBuilder sslBuilder = createSslContextBuilder(ignoreSSLErrors, keyStorePath, keyStorePassword, trustStorePath, trustStorePassword);
        return sslBuilder != null ? sslBuilder.build() : null;
    }

    private static SSLContextBuilder createSslContextBuilder(Boolean ignoreSSLErrors, String keyStorePath, String keyStorePassword, String trustStorePath, String trustStorePassword) throws Exception {
        SSLContextBuilder sslBuilder = null;
        KeyStore keystore = getKeyStore(keyStorePath, keyStorePassword);
        KeyStore truststore = getKeyStore(trustStorePath, trustStorePassword);
        if (keystore != null || truststore != null || ignoreSSLErrors != null && ignoreSSLErrors.booleanValue()) {
            sslBuilder = new SSLContextBuilder();
            if (keystore != null) {
                sslBuilder.loadKeyMaterial(keystore, keyStorePassword.toCharArray());
            }
            TrustStrategy strategy = null;
            if (ignoreSSLErrors) {
                strategy = new TrustSelfSignedStrategy();
            }
            sslBuilder.loadTrustMaterial(truststore, strategy);
        }
        return sslBuilder;
    }

    private static KeyStore getKeyStore(String keyStorePath, String keyStorePassword) throws KeyStoreException, NoSuchAlgorithmException, CertificateException, IOException {
        KeyStore keystore = null;
        if (StringUtils.isNotEmpty(keyStorePath)) {
            File keyStoreFile = new File(keyStorePath);
            keystore = loadKeyStore(keyStoreFile, keyStorePassword != null ? keyStorePassword.toCharArray() : null);
        }
        return keystore;
    }

    private static KeyStore loadKeyStore(File keystoreFile, char[] keystorePwd) throws KeyStoreException, NoSuchAlgorithmException, CertificateException, IOException {
        if (keystoreFile == null) {
            return null;
        }
        KeyStore keystore = KeyStore.getInstance("JKS");
        FileInputStream is = null;
        try {
            is = new FileInputStream(keystoreFile);
            keystore.load(is, keystorePwd);
        } catch (Throwable throwable) {
            closeQuietly(is);
            throw throwable;
        }
        closeQuietly(is);
        return keystore;
    }

    private static void closeQuietly(InputStream closeable) {
        try {
            if (closeable != null) {
                closeable.close();
            }
        } catch (IOException ioe) {
            LOG.error("ERROR Closing InputStream - {}", ioe.getMessage());
        }
    }

    private static void logErrorIfHeaderIsMalformed(JSONObject headers) {
        if (headers != null && headers.length() == 0) {
            LOG.error("Error constructing headers JSONObject");
        }
    }

    public static String getCookies(String url, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpGet get = new HttpGet(url);
        String result = "";
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    get.addHeader(headerName, headerValue);
                }
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            context.setCookieStore(new BasicCookieStore());
            CloseableHttpResponse response = client.execute(get, context);
            try {
                result = cookiesToString(context.getCookieStore().getCookies());
            } finally {
                response.close();
            }
        } finally {
            try {
                get.reset();
            } catch (Exception eRelease) {
                LOG.info("GetCookies ERROR, exception caught resetting HttpGet: {}", eRelease.getMessage());
            }
            client.close();
        }
        return result;
    }

    public static void delete(String url, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpDelete delete = new HttpDelete(url);
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    delete.addHeader(headerName, headerValue);
                }
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(delete, context);
            response.close();
        } finally {
            try {
                delete.reset();
            } catch (Exception eRelease) {
                LOG.info("Delete ERROR, exception caught resetting HttpDelete: {}", eRelease.getMessage());
            }
            client.close();
        }
    }

    public static String loadText(String url, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme, boolean appendHeader) throws Exception {
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpGet get = new HttpGet(url);
        String result = "";
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    get.addHeader(headerName, headerValue);
                }
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(get, context);
            try {
                result = readFromStream(response.getEntity().getContent(), true);
                if (withCookies) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    result = cookieResult + ";" + result;
                }
                if (headers != null && appendHeader) {
                    result = result + ";" + headersToString(headers);
                }
            } finally {
                response.close();
            }
        } finally {
            try {
                get.reset();
            } catch (Exception eRelease) {
                LOG.info("LoadText ERROR, exception caught resetting HttpGet: {}", eRelease.getMessage());
            }
            client.close();
        }
        return result;
    }


    public static JSONObject loadJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout) throws Exception {
        return loadJSON(url, username, password, headers, ignoreSSLErrors, withCookies, timeout, null, null, null, null, null, null, null);
    }

    public static JSONObject loadJSON(String url, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        return loadJSON(url, username, password, headers, ignoreSSLErrors, withCookies, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme, false);
    }

    public static JSONObject loadJSON(String url, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme, Boolean includeRespStatus) throws Exception {

        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpGet get = new HttpGet(url);
        JSONObject json = null;
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    get.addHeader(headerName, headerValue);
                }
            }
            get.addHeader(ACCEPT_HEADER, APPLICATION_JSON);
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(get, context);
            try {
                if (response.getStatusLine().getStatusCode() == RESTAPIConstants.StatusCode.STATUS_NO_CONTENT.httpCode()) {
                    json = JSONUtilities.createJSON();
                } else {
                    String result = readFromStream(response.getEntity().getContent(), true);
                    json = JSONUtilities.readJSON(result);
                }
                if (withCookies.booleanValue()) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    json.put(COOKIES_PROPERTY, cookieResult);
                }
                if (headers != null) {
                    json.put(HEADERS, headers);
                } else {
                    json.put(HEADERS, "");
                }
                addResponseStatus(includeRespStatus, json, response);
            } finally {
                response.close();
            }
        } finally {
            try {
                get.reset();
            } catch (Exception eRelease) {
                LOG.info("LoadJSON ERROR, exception caught resetting HttpGet: {}", eRelease.getMessage());
            }
            client.close();
        }
        return json;
    }

    public static String postText(String url, String content, String contentType, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        if (StringUtils.isEmpty(contentType)) {
            contentType = "text/plain";
        }
        HttpPost post = new HttpPost(url);
        String result = "";
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    post.addHeader(headerName, headerValue);
                }
            }
            if (content != null) {
                post.setEntity(new StringEntity(content, ContentType.create(contentType, RESTAPIConstants.getUTF8Charset())));
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(post, context);
            try {
                result = readFromStream(response.getEntity().getContent(), true);
                if (withCookies.booleanValue()) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    result = cookieResult + "^" + result;
                }
                if (headers != null) {
                    result = result + "^" + headersToString(headers);
                }
            } finally {
                response.close();
            }
        } finally {
            try {
                post.reset();
            } catch (Exception eRelease) {
                LOG.info("PostText ERROR, exception caught resetting HttpPost: {}", eRelease.getMessage());
            }
            client.close();
        }
        return result;
    }

    public static JSONObject postMultipart(String url, HttpEntity httpEntity, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {

        JSONObject result = JSONUtilities.createJSON();
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpPost post = new HttpPost(url);
        try {
            String headerName;
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    post.addHeader(headerName, headerValue);
                }
            }
            post.setEntity(httpEntity);
            CloseableHttpResponse response = client.execute(post);
            Throwable throwable = null;
            try {
                String stringResult = readFromStream(response.getEntity().getContent(), true);
                result = JSONUtilities.readJSON(stringResult);
            } catch (Throwable stringResult) {
                throwable = stringResult;
                throw stringResult;
            } finally {
                if (response != null) {
                    if (throwable != null) {
                        try {
                            response.close();
                        } catch (Throwable stringResult) {
                            throwable.addSuppressed(stringResult);
                        }
                    } else {
                        response.close();
                    }
                }
            }
        } finally {
            try {
                post.reset();
            } catch (Exception eRelease) {
                LOG.info("PostFile ERROR, exception caught resetting HttpPost: {}", eRelease.getMessage());
            }
            client.close();
        }
        return result;
    }

    public static JSONObject postJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout) throws Exception {
        return postJSON(url, content, username, password, headers, ignoreSSLErrors, withCookies, timeout, null, null, null, null, null, null, null);
    }

    public static JSONObject postJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        return postJSON(url, content, username, password, headers, ignoreSSLErrors, withCookies, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme, false);
    }

    public static JSONObject postJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme, Boolean includeRespStatus) throws Exception {
        JSONObject json = null;
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpPost post = new HttpPost(url);
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    post.addHeader(headerName, headerValue);
                }
            }
            post.addHeader(ACCEPT_HEADER, APPLICATION_JSON);
            if (content != null) {
                post.setEntity(new StringEntity(JSONUtilities.writeJSON(content), ContentType.create(APPLICATION_JSON, RESTAPIConstants.getUTF8Charset())));
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(post, context);
            try {

                if (response.getStatusLine().getStatusCode() == RESTAPIConstants.StatusCode.STATUS_NO_CONTENT.httpCode()) {
                    json = JSONUtilities.createJSON();
                } else {
                    String result = readFromStream(response.getEntity().getContent(), true);
                    json = JSONUtilities.readJSON(result);
                }

                if (withCookies.booleanValue()) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    json.put(COOKIES_PROPERTY, cookieResult);
                }
                if (headers != null) {
                    json.put(HEADERS, headers);
                } else {
                    json.put(HEADERS, "");
                }
                addResponseStatus(includeRespStatus, json, response);
            } finally {
                response.close();
            }
        } finally {
            try {
                post.reset();
            } catch (Exception eRelease) {
                LOG.info("PostJSON ERROR, exception caught resetting HttpPost: {}", eRelease.getMessage());
            }
            client.close();
        }
        return json;
    }

    private static void addResponseStatus(Boolean includeRespStatus, JSONObject json, CloseableHttpResponse response) throws JSONException {
        if (includeRespStatus != null && includeRespStatus.booleanValue()) {
            JSONObject status = JSONUtilities.createJSON();
            StatusLine statusLine = response.getStatusLine();
            status.put(PROTOCOL_VERSION, statusLine.getProtocolVersion());
            status.put(STATUS_CODE, statusLine.getStatusCode());
            status.put(REASON_PHRASE, statusLine.getReasonPhrase());
            json.put(RESPONSE_STATUS, status);
        }
    }

    public static JSONObject putJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout) throws Exception {
        return putJSON(url, content, username, password, headers, ignoreSSLErrors, withCookies, timeout, null, null, null, null, null, null, null);
    }

    public static JSONObject putJSON(String url, JSONObject content, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        JSONObject json = null;
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        HttpPut put = new HttpPut(url);
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    put.addHeader(headerName, headerValue);
                }
            }
            put.addHeader(ACCEPT_HEADER, APPLICATION_JSON);
            if (content != null) {
                put.setEntity(new StringEntity(JSONUtilities.writeJSON(content), ContentType.create(APPLICATION_JSON, RESTAPIConstants.getUTF8Charset())));
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(put, context);
            try {
                if (response.getStatusLine().getStatusCode() == RESTAPIConstants.StatusCode.STATUS_NO_CONTENT.httpCode()) {
                    json = JSONUtilities.createJSON();
                } else {
                    String result = readFromStream(response.getEntity().getContent(), true);
                    json = JSONUtilities.readJSON(result);
                }
                if (withCookies) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    json.put(COOKIES_PROPERTY, cookieResult);
                }
                if (headers != null) {
                    json.put(HEADERS, headers);
                } else {
                    json.put(HEADERS, "");
                }
            } finally {
                response.close();
            }
        } finally {
            try {
                put.reset();
            } catch (Exception eRelease) {
                LOG.info("PutJSON ERROR, exception caught resetting HttpPut: {}", eRelease.getMessage());
            }
            client.close();
        }
        return json;
    }

    public static String putText(String url, String content, String contentType, String username, String password, JSONObject headers, Boolean ignoreSSLErrors, Boolean withCookies, Double timeout, Boolean useNTLM, String workstation, String domain, Boolean useProxy, String proxyHost, Integer proxyPort, String proxyScheme) throws Exception {
        String result = "";
        CloseableHttpClient client = createHttpClient(username, password, ignoreSSLErrors, timeout, useNTLM, workstation, domain, useProxy, proxyHost, proxyPort, proxyScheme);
        if (StringUtils.isEmpty(contentType)) {
            contentType = "text/plain";
        }
        HttpPut put = new HttpPut(url);
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    String headerName = iHeaders.next();
                    String headerValue = headers.get(headerName).toString();
                    put.addHeader(headerName, headerValue);
                }
            }
            if (content != null) {
                put.setEntity(new StringEntity(content, ContentType.create(contentType, RESTAPIConstants.getUTF8Charset())));
            }
            HttpClientContext context = createClientContext();
            enablePremptiveAuthentication(context, url);
            CloseableHttpResponse response = client.execute(put, context);
            try {
                result = readFromStream(response.getEntity().getContent(), true);
                if (withCookies.booleanValue()) {
                    String cookieResult = cookiesToString(context.getCookieStore().getCookies());
                    result = cookieResult + ";" + result;
                }
                if (headers != null) {
                    result = result + ";" + headersToString(headers);
                }
            } finally {
                response.close();
            }
        } finally {
            try {
                put.reset();
            } catch (Exception eRelease) {
                LOG.info("PutText ERROR, exception caught resetting HttpPut: {}", eRelease.getMessage());
            }
            client.close();
        }
        return result;
    }

    public static String headersToString(JSONObject headers) {
        StringBuilder headerString = new StringBuilder();
        boolean isFirst = true;
        try {
            if (headers != null) {
                logErrorIfHeaderIsMalformed(headers);
                Iterator<String> iHeaders = headers.keys();
                while (iHeaders.hasNext()) {
                    if (isFirst) {
                        isFirst = false;
                    } else {
                        headerString.append(":");
                    }
                    String headerName = iHeaders.next();
                    headerString.append(headerName);
                    headerString.append('=');
                    headerString.append(headers.get(headerName).toString());
                }
            }
        } catch (Exception ex) {
            LOG.error("ERROR converting headers to string - {}", ex.getMessage());
            return "";
        }
        return headerString.toString();
    }

    public static String cookiesToString(List<Cookie> cookies) {
        StringBuilder cookieResult = new StringBuilder();
        if (!CollectionUtils.isEmpty(cookies)) {
            boolean isFirst = true;
            for (Cookie cookie : cookies) {
                if (isFirst) {
                    isFirst = false;
                } else {
                    cookieResult.append("; ");
                }
                cookieResult.append(cookie.getName());
                cookieResult.append('=');
                cookieResult.append(cookie.getValue());
            }
        }
        return cookieResult.toString();
    }


    public static String readFromStream(InputStream stream) throws Exception {
        return readFromStream(stream, true);
    }

    public static String readFromStream(InputStream stream, boolean withClose) throws Exception {

        StringBuffer buffer;
        block27:
        {
            int length = 8192;
            buffer = new StringBuffer();
            try (InputStreamReader isr = new InputStreamReader(stream, StandardCharsets.UTF_8);
                 BufferedReader in = new BufferedReader(isr, length)) {
                int ch;
                while ((ch = in.read()) > -1) {
                    buffer.append((char) ch);
                }
                if (!withClose) {
                    break block27;
                }
                try {
                    in.close();
                    stream.close();
                } catch (Exception exception) {
                    // empty catch block
                }
            }
        }
        return buffer.toString();
    }
}

