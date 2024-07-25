package com.streamsets.lib.security.http;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public abstract class AbstractAuthHttpServlet extends HttpServlet {
   protected abstract SSOService getSsoService();

   protected void doHead(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }

   protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }

   protected void doPut(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }

   protected void doDelete(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }

   protected void doOptions(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }

   protected void doTrace(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
      res.sendError(405);
   }
}
