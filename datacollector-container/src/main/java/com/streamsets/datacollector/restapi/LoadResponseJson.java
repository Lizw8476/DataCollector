package com.streamsets.datacollector.restapi;

import com.streamsets.datacollector.restapi.bean.IssuesJson;
import com.streamsets.datacollector.runner.explorer.Loader;

public class LoadResponseJson {
   private final Loader.Response loadResponse;

   public LoadResponseJson(Loader.Response loadResponse) {
      this.loadResponse = loadResponse;
   }

   public Loader.Status getStatus() {
      return this.loadResponse.getStatus();
   }

   public IssuesJson getIssues() {
      return this.loadResponse.getIssues() == null ? null : new IssuesJson(this.loadResponse.getIssues());
   }
}
