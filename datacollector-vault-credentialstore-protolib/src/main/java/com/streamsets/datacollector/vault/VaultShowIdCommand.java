package com.streamsets.datacollector.vault;

import io.airlift.airline.Command;

@Command(
   name = "show-id",
   description = "Shows Vault ID"
)
public class VaultShowIdCommand implements Runnable {
   public void run() {
      System.out.println(Vault.calculateUserId("*"));
   }
}
