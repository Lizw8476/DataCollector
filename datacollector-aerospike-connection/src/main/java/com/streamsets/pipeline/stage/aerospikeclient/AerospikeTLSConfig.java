package com.streamsets.pipeline.stage.aerospikeclient;

import com.aerospike.client.policy.TlsPolicy;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.math.BigInteger;
import java.util.List;

public class AerospikeTLSConfig {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "TLS for login only",
      description = "Use TLS connection only for logging authentication",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean forLoginOnly = false;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "TLS Ciphers",
      description = "Allowable TLS ciphers that the client can use for secure connections. Allow default ciphers defined by JVM by default.",
      displayPosition = 110,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public List ciphers;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "TLS protocols",
      description = "Allowable TLS protocols that the client can use for secure connections. Default TLSv1.2",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public List protocols;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "TLS revoke certificates",
      description = "Reject certificates whose serial numbers match a serial number in this array.",
      displayPosition = 130,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public List revokeCertificates;

   public TlsPolicy getTlsPolicy() {
      TlsPolicy tlsPolicy = new TlsPolicy();
      tlsPolicy.forLoginOnly = this.forLoginOnly;
      tlsPolicy.ciphers = this.ciphers != null && !this.ciphers.isEmpty() ? (String[])this.ciphers.toArray(new String[0]) : null;
      tlsPolicy.protocols = this.protocols != null && !this.protocols.isEmpty() ? (String[])this.protocols.toArray(new String[0]) : new String[]{"TLSv1.2"};
      //tlsPolicy.revokeCertificates = this.revokeCertificates != null && !this.revokeCertificates.isEmpty() ? (BigInteger[])this.revokeCertificates.stream().map(BigInteger::valueOf).toArray((x$0) -> {
      tlsPolicy.revokeCertificates = this.revokeCertificates != null && !this.revokeCertificates.isEmpty() ? (BigInteger[])this.revokeCertificates.stream().map(s->BigInteger.valueOf((long) s)).toArray((x$0) -> {
         return new BigInteger[x$0];
      }) : null;
      return tlsPolicy;
   }
}
