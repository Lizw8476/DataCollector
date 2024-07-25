package com.streamsets.datacollector.http;

import java.io.IOException;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

public class LoginServlet extends HttpServlet {
   protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      this.doPost(req, resp);
   }

   protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
      HttpSession session = req.getSession();
      String user = req.getParameter("j_username");
      String pass = req.getParameter("j_password");
      String basePath = req.getParameter("basePath");
      if (basePath == null || basePath.trim().length() == 0) {
         basePath = "/";
      }

      String redirectURL = (String)session.getAttribute("org.eclipse.jetty.security.form_URI");
      if (redirectURL != null && redirectURL.contains("rest/v1/") || !basePath.equals("/")) {
         session.setAttribute("org.eclipse.jetty.security.form_URI", basePath);
      }

      resp.sendRedirect(basePath + "j_security_check?j_username=" + user + "&j_password=" + pass);
   }
}
