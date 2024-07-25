package com.streamsets.datacollector.event.json;

public class WorkerInfoJson {
   private String workerURL;
   private String workerId;

   public String getWorkerURL() {
      return this.workerURL;
   }

   public void setWorkerURL(String workerURL) {
      this.workerURL = workerURL;
   }

   public String getWorkerId() {
      return this.workerId;
   }

   public void setWorkerId(String workerId) {
      this.workerId = workerId;
   }
}
