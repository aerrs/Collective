package cc.clancollective.plugin.bingo;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.util.ImageUtil;

@Singleton
public class BingoCapture
{
	private static final int[] CHAT = {InterfaceID.Chatbox.CHATAREA, InterfaceID.PmChat.CONTAINER};

	private final Client client;
	private final ClientThread clientThread;
	private final DrawManager drawManager;
	private final ScheduledExecutorService executor;

	@Inject
	BingoCapture(final Client client, final ClientThread clientThread, final DrawManager drawManager,
		final ScheduledExecutorService executor)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.drawManager = drawManager;
		this.executor = executor;
	}

	public void take(final boolean hideChat, final Consumer<byte[]> done)
	{
		final List<Rectangle> areas = hideChat ? chatAreas() : Collections.emptyList();
		final int canvasWidth = client.getCanvasWidth();
		final int canvasHeight = client.getCanvasHeight();
		final List<Widget> hidden = hideChat ? hideChat() : Collections.emptyList();
		drawManager.requestNextFrameListener(frame ->
		{
			final BufferedImage image = ImageUtil.bufferedImageFromImage(frame);
			clientThread.invokeLater(() -> hidden.forEach(w -> w.setHidden(false)));
			executor.execute(() -> done.accept(jpeg(cover(image, areas, canvasWidth, canvasHeight))));
		});
	}

	private List<Rectangle> chatAreas()
	{
		final List<Rectangle> areas = new ArrayList<>();
		for (final int id : CHAT)
		{
			final Widget widget = client.getWidget(id);
			if (widget != null && !widget.isHidden())
			{
				final Rectangle bounds = widget.getBounds();
				if (bounds != null && !bounds.isEmpty())
				{
					areas.add(bounds);
				}
			}
		}
		return areas;
	}

	static BufferedImage cover(final BufferedImage image, final List<Rectangle> areas, final int canvasWidth,
		final int canvasHeight)
	{
		if (areas.isEmpty() || canvasWidth <= 0 || canvasHeight <= 0)
		{
			return image;
		}
		final double sx = (double) image.getWidth() / canvasWidth;
		final double sy = (double) image.getHeight() / canvasHeight;
		final Graphics2D g = image.createGraphics();
		g.setColor(Color.BLACK);
		for (final Rectangle r : areas)
		{
			final int x = (int) Math.floor(r.x * sx);
			final int y = (int) Math.floor(r.y * sy);
			g.fillRect(x, y, (int) Math.ceil((r.x + r.width) * sx) - x, (int) Math.ceil((r.y + r.height) * sy) - y);
		}
		g.dispose();
		return image;
	}

	private List<Widget> hideChat()
	{
		final List<Widget> hidden = new ArrayList<>();
		for (final int id : CHAT)
		{
			final Widget widget = client.getWidget(id);
			if (widget != null && !widget.isSelfHidden())
			{
				widget.setHidden(true);
				hidden.add(widget);
			}
		}
		return hidden;
	}

	static byte[] jpeg(final BufferedImage image)
	{
		final BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = rgb.createGraphics();
		g.drawImage(image, 0, 0, null);
		g.dispose();
		try (ByteArrayOutputStream out = new ByteArrayOutputStream())
		{
			return ImageIO.write(rgb, "jpg", out) ? out.toByteArray() : null;
		}
		catch (IOException e)
		{
			return null;
		}
	}
}
