// Copyright © 2026 Khrustal & Mann
//              MELBOURNE, VICTORIA, AUSTRALIA, 3000
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
// implied. See the License for the specific language governing
// permissions and limitations under the License.
//
package com.targetcore;

/**
 * The seal mode over the flat C ABI -- the four {@code p2peerhub_seal_mode_*}
 * entry points, added in Targetcore 3.12.0 (p2p_performance T1d).
 *
 * <p>What it proves: a new hub writes {@link P2PeerHub.SealMode#PER_MESSAGE}
 * and accepts context bodies; both setters take and read back; and the switch
 * is the binding reaching the kernel, not a field kept on the Java side. The
 * kernel half -- that CONTEXT actually writes v3, rotates, refuses and flushes
 * -- is MscsUnitTests' p2p_sealmode; this is the binding reaching it.
 *
 * <p>Verdict = exit code: 0 PASS, 1 FAIL.
 */
public class SmokeTestSealMode {

    private static int fails = 0;

    private static void check(boolean ok, String msg) {
        System.out.println((ok ? "ok  : " : "FAIL: ") + msg);
        if (!ok) fails++;
    }

    public static void main(String[] args) {
        Targetcore.startup(16);
        try (P2PeerHub hub = new P2PeerHub("SealModeSmoke")) {
            check(hub.getSealModeOutbound() == P2PeerHub.SealMode.PER_MESSAGE,
                  "a new hub writes PER_MESSAGE");
            check(hub.isSealContextAccepted(),
                  "and opens context bodies without being told to");

            hub.sealModeOutbound(P2PeerHub.SealMode.CONTEXT);
            check(hub.getSealModeOutbound() == P2PeerHub.SealMode.CONTEXT,
                  "sealModeOutbound(CONTEXT) takes");

            hub.sealModeOutbound(P2PeerHub.SealMode.CONTEXT, 16, 60);
            check(hub.getSealModeOutbound() == P2PeerHub.SealMode.CONTEXT,
                  "and with explicit bounds");

            hub.sealModeOutbound(P2PeerHub.SealMode.PER_MESSAGE);
            check(hub.getSealModeOutbound() == P2PeerHub.SealMode.PER_MESSAGE,
                  "and back to PER_MESSAGE");

            hub.sealModeAccept(false);
            check(!hub.isSealContextAccepted(), "sealModeAccept(false) takes");
            hub.sealModeAccept(true);
            check(hub.isSealContextAccepted(), "and back");
        } finally {
            Targetcore.cleanup();
        }

        if (fails != 0) {
            System.out.println("SmokeTestSealMode FAILED: " + fails);
            System.exit(1);
        }
        System.out.println("SmokeTestSealMode passed.");
    }
}
