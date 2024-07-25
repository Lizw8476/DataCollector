package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.Cluster;
import com.datastax.driver.core.CodecRegistry;
import com.datastax.driver.core.QueryLogger;
import com.datastax.driver.core.QueryOptions;
import com.datastax.driver.core.RemoteEndpointAwareJdkSSLOptions;
import com.datastax.driver.core.SocketOptions;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.connection.cassandra.CassandraConnection;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CassandraCluster {
   private static final List SDC_CODECS = ImmutableList.of(new TimeUUIDAsStringCodec(), new UUIDAsStringCodec(), new LocalDateAsDateCodec());
   private static final Logger LOG = LoggerFactory.getLogger(CassandraCluster.class);

   private CassandraCluster() {
   }

   public static Cluster getCluster(CassandraTargetConfig conf) throws StageException {
      RemoteEndpointAwareJdkSSLOptions sslOptions = null;
      if (conf.connection.tlsConfig.isEnabled()) {
         sslOptions = (RemoteEndpointAwareJdkSSLOptions)RemoteEndpointAwareJdkSSLOptions.builder().withSSLContext(conf.connection.tlsConfig.getSslContext()).build();
      }

      SocketOptions socketOptions = new SocketOptions();
      socketOptions.setConnectTimeoutMillis(conf.connectionTimeout);
      socketOptions.setReadTimeoutMillis(conf.readTimeout);
      QueryOptions queryOptions = new QueryOptions();
      queryOptions.setConsistencyLevel(conf.consistencyLevel);
      List contactPoints = getContactPointsInetAddress(conf.connection.contactPoints);
      Cluster cluster = Cluster.builder().addContactPoints(contactPoints).withSSL(sslOptions).withAuthProvider(CassandraAuthProvider.getAuthProvider(conf.connection.authProviderOption, conf.connection.credentialsConfig.username.get(), conf.connection.credentialsConfig.password.get())).withProtocolVersion(conf.connection.protocolVersion).withPort(conf.connection.port).withCodecRegistry((new CodecRegistry()).register(SDC_CODECS)).withSocketOptions(socketOptions).withQueryOptions(queryOptions).build();
      if (conf.logSlowQueries) {
         QueryLogger queryLogger = QueryLogger.builder().withConstantThreshold(conf.slowQueryThreshold).build();
         cluster.register(queryLogger);
      }

      return cluster;
   }

   public static Cluster getCluster(CassandraConnection connection) throws StageException {
      RemoteEndpointAwareJdkSSLOptions sslOptions = null;
      if (connection.tlsConfig.isEnabled()) {
         sslOptions = (RemoteEndpointAwareJdkSSLOptions)RemoteEndpointAwareJdkSSLOptions.builder().withSSLContext(connection.tlsConfig.getSslContext()).build();
      }

      List contactPoints = getContactPointsInetAddress(connection.contactPoints);
      return Cluster.builder().addContactPoints(contactPoints).withSSL(sslOptions).withAuthProvider(CassandraAuthProvider.getAuthProvider(connection.authProviderOption, connection.credentialsConfig.username.get(), connection.credentialsConfig.password.get())).withProtocolVersion(connection.protocolVersion).withPort(connection.port).withCodecRegistry((new CodecRegistry()).register(SDC_CODECS)).withSocketOptions(new SocketOptions()).withQueryOptions(new QueryOptions()).build();
   }

   private static List getContactPointsInetAddress(List contactPoints) {
      List contactPointsAddresses = new ArrayList(contactPoints.size());
      Iterator var2 = contactPoints.iterator();

      while(var2.hasNext()) {
         String address = (String)var2.next();

         try {
            contactPointsAddresses.add(InetAddress.getByName(address));
         } catch (UnknownHostException var5) {
            LOG.error(Errors.CASSANDRA_04.getMessage(), address, var5);
         }
      }

      return contactPointsAddresses;
   }
}
