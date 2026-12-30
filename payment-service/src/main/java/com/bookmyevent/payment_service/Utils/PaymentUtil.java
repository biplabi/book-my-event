package com.bookmyevent.payment_service.Utils;

import com.razorpay.RazorpayException;
import org.apache.commons.codec.binary.Hex;
import org.json.JSONObject;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;

public class PaymentUtil {
    public static boolean verifyPaymentSignature(JSONObject attributes, String apiSecret)
            throws RazorpayException {
        String expectedSignature = attributes.getString("razorpay_signature");
        String orderId = attributes.getString("razorpay_order_id");
        String paymentId = attributes.getString("razorpay_payment_id");
        String payload = orderId + '|' + paymentId;

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(apiSecret.getBytes("UTF-8"), "HmacSHA256"));
            String actualSignature = new String(Hex.encodeHex(mac.doFinal(payload.getBytes())));
            return MessageDigest.isEqual(actualSignature.getBytes(), expectedSignature.getBytes());
        } catch (Exception e) {
            throw new RazorpayException(e.getMessage());
        }
    }
}
