package cc.clancollective.plugin.bingo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Collections;
import org.junit.Test;

public class BingoCaptureTest
{
	@Test
	public void screenshotEncodesAsJpeg()
	{
		final byte[] jpeg = BingoCapture.jpeg(new BufferedImage(40, 30, BufferedImage.TYPE_INT_ARGB));
		assertTrue(jpeg != null && jpeg.length > 2 && (jpeg[0] & 0xFF) == 0xFF && (jpeg[1] & 0xFF) == 0xD8);
	}

	@Test
	public void chatAreaIsPaintedOver()
	{
		final BufferedImage image = white(100, 80);
		BingoCapture.cover(image, Collections.singletonList(new Rectangle(0, 50, 60, 30)), 100, 80);
		assertEquals(Color.BLACK.getRGB(), image.getRGB(0, 50));
		assertEquals(Color.BLACK.getRGB(), image.getRGB(59, 79));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(60, 79));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(0, 49));
	}

	@Test
	public void stretchedFrameScalesTheCover()
	{
		final BufferedImage image = white(200, 160);
		BingoCapture.cover(image, Collections.singletonList(new Rectangle(0, 50, 60, 30)), 100, 80);
		assertEquals(Color.BLACK.getRGB(), image.getRGB(119, 159));
		assertEquals(Color.BLACK.getRGB(), image.getRGB(0, 100));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(120, 159));
		assertEquals(Color.WHITE.getRGB(), image.getRGB(0, 99));
	}

	@Test
	public void noAreasLeavesTheFrameAlone()
	{
		final BufferedImage image = white(20, 20);
		BingoCapture.cover(image, Collections.emptyList(), 20, 20);
		assertEquals(Color.WHITE.getRGB(), image.getRGB(5, 5));
	}

	private static BufferedImage white(final int w, final int h)
	{
		final BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		final Graphics2D g = image.createGraphics();
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, w, h);
		g.dispose();
		return image;
	}
}
