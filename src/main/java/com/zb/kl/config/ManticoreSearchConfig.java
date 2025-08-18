package com.zb.kl.config;

import com.manticoresearch.client.ApiClient;
import com.manticoresearch.client.api.IndexApi;
import com.manticoresearch.client.api.SearchApi;
import com.manticoresearch.client.api.UtilsApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Author: wyt
 * @CreateTime: 2025-06-16  17:44
 * @Description: TODO
 */
@Configuration
public class ManticoreSearchConfig {

    @Value("${manticoreSearch.url}")
    private String manticoreUrl;
    @Bean
    public ApiClient getApiClient(){
        ApiClient defaultClient = com.manticoresearch.client.Configuration.getDefaultApiClient();
        defaultClient.setBasePath(manticoreUrl);
        return defaultClient;
    }

    @Bean
    public IndexApi getIndexApi(ApiClient apiClient){
        return new IndexApi(apiClient);
    }

    @Bean
    public SearchApi getSearchApi(ApiClient apiClient){
        return new SearchApi(apiClient);
    }

    @Bean
    public UtilsApi getUtilsApi(ApiClient apiClient){
        return new UtilsApi(apiClient);
    }

}
