package com.streamsets.datacollector.restapi.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import javax.ws.rs.Produces;
import javax.ws.rs.ext.ContextResolver;
import javax.ws.rs.ext.Provider;

@Provider
@Produces({"application/json"})
public class JsonConfigurator implements ContextResolver {
   private ObjectMapper objectMapper = ObjectMapperFactory.get();

   public JsonConfigurator() throws Exception {
   }

   public ObjectMapper getContext(Class objectType) {
      return this.objectMapper;
   }
}
