package com.streamsets.pipeline.stage.origin.restservice;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.lib.http.HttpReceiver;
import com.streamsets.pipeline.lib.http.HttpReceiverServlet;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.BlockingQueue;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class RestServiceReceiverServlet extends HttpReceiverServlet {
   RestServiceReceiverServlet(Stage.Context context, HttpReceiver receiver, BlockingQueue errorQueue) {
      super(context, receiver, errorQueue);
   }

   public void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
      if (request.getMethod().equalsIgnoreCase("PATCH")) {
         this.doPatch(request, response);
      } else {
         super.service(request, response);
      }

   }

   protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      this.doPost(req, res);
   }

   protected void doHead(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      this.doPost(req, res);
   }

   protected void doPut(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      this.doPost(req, res);
   }

   protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      this.doPost(req, res);
   }

   private void doPatch(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      this.doPost(req, res);
   }

   protected void processRequest(HttpServletRequest req, InputStream is, HttpServletResponse resp) throws IOException {
      if (this.getReceiver().process(req, is, resp)) {
         this.requestMeter.mark();
      } else {
         resp.sendError(500, "Record(s) didn't reach all destinations");
         this.errorRequestMeter.mark();
      }

   }
}
