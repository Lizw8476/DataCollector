package com.streamsets.datacollector.security;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

public class GroupsInScope {
   public static final User ANONYMOUS_USER = new User(null);
   private static final User UNKNOWN_USER = new User(null);
   private static final ThreadLocal<User> USER_IN_SCOPE_TL = new ThreadLocal();

   private static final Set<String> BYPASS_GROUPS = new HashSet<>();
   private static final String ALL_GROUP = "all";
   private static final ThreadLocal<Set<String>> GROUPS_IN_SCOPE_TL = new ThreadLocal<>();


   public static  <T> T execute(Set<String> userGroups, Callable<T> callable) throws Exception {
      return execute(UNKNOWN_USER, userGroups, callable);
   }

   public static <T> T execute(User user, Set<String> userGroups, Callable<T> callable) throws Exception {
      Utils.checkNotNull(user, "user");
      Utils.checkNotNull(callable, "callable");

      T var3;
      try {
         GROUPS_IN_SCOPE_TL.set(userGroups);
         USER_IN_SCOPE_TL.set(user);
         var3 = callable.call();
      } finally {
         GROUPS_IN_SCOPE_TL.remove();
         USER_IN_SCOPE_TL.remove();
      }

      return var3;
   }

   public static <T> T executeIgnoreGroups(Callable<T> callable) throws Exception {
      return execute(BYPASS_GROUPS, callable);
   }


   public static Set<String> getUserGroupsInScope() {
      return GROUPS_IN_SCOPE_TL.get();
   }

   public static User getUserInScope() {
      return (User)USER_IN_SCOPE_TL.get();
   }

   public static Object getPortableGroup(Object group) {
      int atIdx = ((String)group).indexOf("@");
      if (atIdx > -1) {
         group = ((String)group).substring(0, atIdx);
      }

      return group;
   }

   public static boolean isUserGroupInScope(String group, boolean usePortableGroups) {
      Utils.checkNotNull(group, "group");
      Utils.checkState(GROUPS_IN_SCOPE_TL.get() != null, "Not in UserGroupScope scope");
      Set<String> userGroups = GROUPS_IN_SCOPE_TL.get();
      boolean isAllGroup;
      if (usePortableGroups) {
         group = (String) getPortableGroup(group);
         userGroups = (Set)userGroups.stream().map(GroupsInScope::getPortableGroup).collect(Collectors.toSet());
         isAllGroup = group.equals("all");
      } else {
         isAllGroup = group.equals("all") || group.startsWith("all@");
      }

      return GROUPS_IN_SCOPE_TL.get() == BYPASS_GROUPS || isAllGroup || userGroups.contains(group);
   }

   public static class User {
      public final String name;

      public User(String name) {
         this.name = name;
      }

      public boolean isUnknown() {
         return this == GroupsInScope.UNKNOWN_USER;
      }

      public boolean isAnonymous() {
         return this == GroupsInScope.ANONYMOUS_USER;
      }
   }
}
