package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.AuthProvider;
import com.datastax.driver.core.PlainTextAuthProvider;
import com.datastax.driver.dse.auth.DseGSSAPIAuthProvider;
import com.datastax.driver.dse.auth.DsePlainTextAuthProvider;
import com.streamsets.pipeline.lib.connection.cassandra.AuthProviderOption;
import java.security.AccessControlContext;
import java.security.AccessController;
import javax.security.auth.Subject;

public class CassandraAuthProvider {
   public static AuthProvider getAuthProvider(AuthProviderOption authProviderOption, String username, String password) throws IllegalArgumentException {
      switch (authProviderOption) {
         case NONE:
            return AuthProvider.NONE;
         case PLAINTEXT:
            return new PlainTextAuthProvider(username, password);
         case DSE_PLAINTEXT:
            return new DsePlainTextAuthProvider(username, password);
         case KERBEROS:
            AccessControlContext accessContext = AccessController.getContext();
            Subject subject = Subject.getSubject(accessContext);
            return DseGSSAPIAuthProvider.builder().withSubject(subject).build();
         default:
            throw new IllegalArgumentException("Unrecognized AuthProvider: " + authProviderOption);
      }
   }
}
