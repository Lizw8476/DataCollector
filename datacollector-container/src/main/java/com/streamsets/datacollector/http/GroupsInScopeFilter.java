package com.streamsets.datacollector.http;

import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.main.UserGroupManager;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.security.GroupsInScope;
import com.streamsets.lib.security.http.SSOPrincipal;
import com.streamsets.pipeline.lib.util.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.security.Principal;
import java.util.Set;
import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;

public class GroupsInScopeFilter implements Filter {
   private UserGroupManager userGroupManager;
   private static final Logger LOG = LoggerFactory.getLogger(GroupsInScopeFilter.class);

   protected UserGroupManager getUserGroupManager() {
      return this.userGroupManager;
   }

   public void init(FilterConfig filterConfig) throws ServletException {
      RuntimeInfo runtimeInfo = (RuntimeInfo)filterConfig.getServletContext().getAttribute("runtime-info");
      if (!runtimeInfo.isDPMEnabled()) {
         this.userGroupManager = (UserGroupManager)filterConfig.getServletContext().getAttribute("user-group-manager");
      }

   }

   public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
      HttpServletRequest httpReq = (HttpServletRequest)req;
      Set<String> userGroups = ImmutableSet.of("all");
      GroupsInScope.User userInScope = GroupsInScope.ANONYMOUS_USER;
      Principal principal = httpReq.getUserPrincipal();
      if (principal != null) {
         userInScope = new GroupsInScope.User(principal.getName());
         if (principal instanceof SSOPrincipal) {
            userGroups = ((SSOPrincipal)principal).getGroups();
         } else {
            if (this.getUserGroupManager() == null) {
               throw new RuntimeException("DPM is not enabled and there is no UserGroupManager available");
            }

            UserJson user = this.getUserGroupManager().getUser(principal);
            if (user != null) {
               userGroups = ImmutableSet.copyOf(user.getGroups());
            }
         }
      }

      try {
         LOG.info("xxxxxxx GroupsInScopeFilter {}-{}, {}/{}", userInScope.toString(), userGroups.toString(), req.getParameterMap().toString(), res.toString());
         GroupsInScope.execute(userInScope, userGroups, () -> {
            chain.doFilter(req, res);
            return null;
         });
      } catch (Exception var9) {
         ExceptionUtils.throwUndeclared(var9);
      }

   }

   public void destroy() {
      this.userGroupManager = null;
   }
}
