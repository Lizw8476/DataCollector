package com.streamsets.datacollector.security;

import com.streamsets.datacollector.util.system.SystemUtils;
import java.security.AccessControlContext;
import java.security.AccessController;
import java.security.DomainCombiner;
import java.security.PrivilegedAction;
import java.security.PrivilegedActionException;
import java.security.PrivilegedExceptionAction;
import java.security.ProtectionDomain;
import javax.security.auth.AuthPermission;
import javax.security.auth.Subject;
import javax.security.auth.SubjectDomainCombiner;

public class SecurityUtil {
   private static final AuthPermission DO_AS_PERMISSION = new AuthPermission("doAs");

   private static AccessControlContext createContext(Subject subject, AccessControlContext context) {
      return AccessController.doPrivileged((PrivilegedAction<AccessControlContext>) () -> {
         AccessControlContext accessControlContext;
         if (subject == null) {
            accessControlContext = new AccessControlContext(context, null);
         } else {
            accessControlContext = new AccessControlContext(context, new CustomCombiner(new SubjectDomainCombiner(subject), subject));
         }

         return accessControlContext;
      });
   }

   private static void checkDoAsPermission() {
      SecurityManager manager = System.getSecurityManager();
      if (manager != null) {
         manager.checkPermission(DO_AS_PERMISSION);
      }

   }

   public static Object doAs(Subject subject, PrivilegedExceptionAction privilegedExceptionAction) throws PrivilegedActionException {
      checkDoAsPermission();
      if (privilegedExceptionAction == null) {
         throw new RuntimeException("No privileged exception action provided");
      } else {
         return SystemUtils.getJavaVersionNumber() <= 9 ? AccessController.doPrivileged(privilegedExceptionAction, createContext(subject, AccessController.getContext())) : AccessController.doPrivileged(privilegedExceptionAction, AccessController.getContext());
      }
   }

   public static Object doAs(Subject subject, PrivilegedAction privilegedAction) {
      checkDoAsPermission();
      if (privilegedAction == null) {
         throw new RuntimeException("No privileged action provided");
      } else {
         return AccessController.doPrivileged(privilegedAction, createContext(subject, AccessController.getContext()));
      }
   }

   public static class CustomCombiner extends SubjectDomainCombiner {
      private DomainCombiner combiner;
      private Subject subject;

      public CustomCombiner(DomainCombiner domainCombiner, Subject subject) {
         super(subject);
         this.combiner = domainCombiner;
         this.subject = subject;
      }

      public ProtectionDomain[] combine(ProtectionDomain[] currentDomains, ProtectionDomain[] assignedDomains) {
         synchronized(this.subject.getPrincipals()) {
            return this.combiner.combine(currentDomains, assignedDomains);
         }
      }
   }
}
