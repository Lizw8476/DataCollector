package com.streamsets.datacollector.restapi;

import io.swagger.annotations.Api;
import io.swagger.jaxrs.Reader;
import io.swagger.jaxrs.config.ReaderListener;
import io.swagger.models.Swagger;
import io.swagger.models.auth.BasicAuthDefinition;

@Api
public class SwaggerReaderListener implements ReaderListener {
   public void beforeScan(Reader reader, Swagger swagger) {
   }

   public void afterScan(Reader reader, Swagger swagger) {
      swagger.securityDefinition("basic", new BasicAuthDefinition());
   }
}
