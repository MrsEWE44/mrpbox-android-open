package org.microemu.cldc.sms;

import android.widget.Toast;

import javax.microedition.util.ContextHolder;

/**
 * Shared helpers for the emulated SMS transport. The emulator never sends a
 * real (possibly premium-rate) SMS; it tells the user that the message was
 * simulated so games can continue their purchase flow.
 */
public final class SmsEmulator {
	private static final long TOAST_INTERVAL = 1500;
	private static long lastToastTime;

	private SmsEmulator() {
	}

	public static void send(String address, String text) {
		showToast(address);
	}

	public static void showToast(String target) {
		long now = System.currentTimeMillis();
		if (now - lastToastTime < TOAST_INTERVAL) {
			return;
		}
		lastToastTime = now;
		String number = target == null ? "" : target;
		if (number.startsWith("sms://")) {
			number = number.substring("sms://".length());
		}
		final String shown = number;
		final android.app.Activity activity = ContextHolder.getActivity();
		if (activity == null) {
			return;
		}
		activity.runOnUiThread(new Runnable() {
			@Override
			public void run() {
				try {
					Toast.makeText(activity, "已模拟发送短信 → " + shown,
							Toast.LENGTH_SHORT).show();
				} catch (Throwable ignored) {
				}
			}
		});
	}
}
