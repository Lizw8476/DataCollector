package com.streamsets.datacollector.restapi.rbean.rest;

public abstract class RestResource {
   protected RestResource() {
      RestResourceContextFilter.setRestResource();
   }

   public static boolean isRestResource() {
      return RestResourceContextFilter.isRestResource();
   }
}
