package com.streamsets.datacollector.restapi.configuration;

import com.streamsets.datacollector.restapi.rbean.rest.AbstractRestResponse;
import javax.ws.rs.container.ContainerRequestContext;
import javax.ws.rs.container.ContainerResponseContext;
import javax.ws.rs.container.ContainerResponseFilter;

public class RestResponseFilter implements ContainerResponseFilter {
   public void filter(ContainerRequestContext request, ContainerResponseContext response) {
      Object entity = response.getEntity();
      if (entity instanceof AbstractRestResponse) {
         AbstractRestResponse restResponse = (AbstractRestResponse)entity;
         response.setStatus(restResponse.getHttpStatusCode());
      }

   }
}
