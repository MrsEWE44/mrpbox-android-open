/*
 * Copyright 2018 Nikita Shakarun
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.microemu.cldc.sms;
import org.microemu.microedition.io.ConnectionImplementation;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.util.ArrayDeque;

import javax.wireless.messaging.BinaryMessage;
import javax.wireless.messaging.Message;
import javax.wireless.messaging.MessageConnection;
import javax.wireless.messaging.MessageListener;
import javax.wireless.messaging.TextMessage;

public class Connection implements MessageConnection, ConnectionImplementation {
	private static final int MAX_PORT = 65535;
	private static final int MAX_QUEUED_REPLIES = 32;
	private static final long RECEIVE_WAIT = 300;
	private static final long LISTENER_DELAY = 250;

	private final ArrayDeque<Message> incoming = new ArrayDeque<>();
	private volatile MessageListener listener;
	private boolean listenerPending;
	private String name;
	private String address;
	private volatile String lastSentText;
	private volatile boolean closed;

	@Override
	public javax.microedition.io.Connection openConnection(String name, int mode, boolean timeouts) throws IOException {
		String host, port;
		String address = name.substring("sms://".length());
		int portSepIndex = address.lastIndexOf(':');
		if (portSepIndex >= 0) {
			port = address.substring(portSepIndex + 1);
			host = address.substring(0, portSepIndex);
		} else {
			port = "";
			host = address;
		}
		if (host.length() > 0) {
			validateHost(host);
		}
		if (port.length() > 0) {
			validatePort(port);
		}
		this.name = name;
		this.address = address;
		return this;
	}

	@Override
	public Message newMessage(String type) {
		return newMessage(type, address);
	}

	@Override
	public Message newMessage(String type, String address) {
		Message message;
		if (type.equals(TEXT_MESSAGE)) {
			message = new TextMessageImpl(address, 0);
		} else if (type.equals(BINARY_MESSAGE)) {
			message = new BinaryMessageImpl(address, 0);
		} else {
			throw new IllegalArgumentException("Message type is invalid: " + type);
		}
		return message;
	}

	@Override
	public int numberOfSegments(Message message) {
		return 1;
	}

	@Override
	public Message receive() throws IOException, InterruptedIOException {
		long deadline = System.currentTimeMillis() + RECEIVE_WAIT;
		synchronized (incoming) {
			while (true) {
				if (closed) {
					throw new InterruptedIOException("Connection closed");
				}
				Message message = incoming.poll();
				if (message != null) {
					return message;
				}
				long wait = deadline - System.currentTimeMillis();
				if (wait <= 0) {
					break;
				}
				try {
					incoming.wait(wait);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new InterruptedIOException("Interrupted");
				}
			}
		}
		// Emulators cannot wait for an operator reply. Return a synthetic
		// acknowledgement after a short bounded wait so games polling
		// receive() never block their UI/game thread forever.
		return createReply(lastSentText);
	}

	@Override
	public void send(Message message) throws IOException, InterruptedIOException {
		if (message == null) {
			throw new NullPointerException();
		}
		if (closed) {
			throw new IOException("Connection closed");
		}
		String target = message.getAddress();
		if (target == null || target.length() == 0) {
			target = address;
		}
		String text = null;
		if (message instanceof TextMessage) {
			text = ((TextMessage) message).getPayloadText();
		} else if (message instanceof BinaryMessage) {
			byte[] data = ((BinaryMessage) message).getPayloadData();
			text = data == null ? "" : new String(data, "UTF-8");
		}
		lastSentText = text;
		queueReply(text);
		SmsEmulator.send(target, text);

		final MessageListener current = listener;
		if (current != null) {
			synchronized (this) {
				if (listenerPending) {
					return;
				}
				listenerPending = true;
			}
			// Deliver on a worker thread. Notifying the listener directly from
			// send() re-enters game code and can deadlock if the listener calls
			// receive()/send() again. Coalesce burst sends (users tapping the
			// purchase button repeatedly) into a single callback.
			Thread thread = new Thread("j2me-sms-listener") {
				@Override
				public void run() {
					try {
						Thread.sleep(LISTENER_DELAY);
					} catch (InterruptedException ignored) {
					}
					synchronized (Connection.this) {
						listenerPending = false;
					}
					try {
						current.notifyIncomingMessage(Connection.this);
					} catch (Throwable t) {
					}
				}
			};
			thread.setDaemon(true);
			thread.start();
		}
	}

	@Override
	public void setMessageListener(MessageListener listener) throws IOException {
		this.listener = listener;
	}

	@Override
	public void close() throws IOException {
		synchronized (incoming) {
			closed = true;
			incoming.clear();
		}
	}

	private void queueReply(String text) {
		TextMessage reply = new TextMessageImpl(address, System.currentTimeMillis());
		reply.setPayloadText(text == null ? "OK" : text);
		synchronized (incoming) {
			if (closed) {
				return;
			}
			while (incoming.size() >= MAX_QUEUED_REPLIES) {
				incoming.poll();
			}
			incoming.add(reply);
			incoming.notifyAll();
		}
	}

	private Message createReply(String text) {
		TextMessage reply = new TextMessageImpl(address, System.currentTimeMillis());
		reply.setPayloadText(text == null ? "OK" : text);
		return reply;
	}

	private void validateHost(String host) {
		// The emulator does not talk to an operator, so accept alphanumeric
		// service identifiers as well as ordinary phone numbers. Only reject
		// obviously broken values (whitespace/control characters).
		for (int i = 0; i < host.length(); i++) {
			char ch = host.charAt(i);
			if (Character.isWhitespace(ch) || Character.isISOControl(ch)) {
				throw new IllegalArgumentException("Invalid SMS number");
			}
		}
	}

	private void validatePort(String port) {
		for (int i = 0; i < port.length(); i++) {
			if (!Character.isDigit(port.charAt(i))) {
				throw new IllegalArgumentException("Invalid SMS port");
			}
		}
		int portValue = Integer.parseInt(port);
		if (portValue > MAX_PORT || portValue < 0) {
			throw new IllegalArgumentException("Invalid SMS port");
		}
	}
}
