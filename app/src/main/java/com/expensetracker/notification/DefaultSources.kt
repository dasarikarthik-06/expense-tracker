package com.expensetracker.notification

import com.expensetracker.domain.model.NotificationSource
import com.expensetracker.domain.model.SourceType

object DefaultSources {
    val KNOWN_PACKAGES = listOf(
        NotificationSource("src_gpay", SourceType.ANDROID_PACKAGE, "com.google.android.apps.nbu.paisa.user", "Google Pay", isTrusted = true),
        NotificationSource("src_phonepe", SourceType.ANDROID_PACKAGE, "com.phonepe.app", "PhonePe", isTrusted = true),
        NotificationSource("src_paytm", SourceType.ANDROID_PACKAGE, "net.one97.paytm", "Paytm", isTrusted = true),
        NotificationSource("src_cred", SourceType.ANDROID_PACKAGE, "com.dreamplug.androidapp", "CRED", isTrusted = true),
        NotificationSource("src_bhim", SourceType.ANDROID_PACKAGE, "in.org.npci.upiapp", "BHIM", isTrusted = true),
        NotificationSource("src_hdfc_bank", SourceType.ANDROID_PACKAGE, "com.snapwork.hdfc", "HDFC MobileBanking", isTrusted = true),
        NotificationSource("src_sbi_yono", SourceType.ANDROID_PACKAGE, "com.sbi.lotusintouch", "SBI YONO", isTrusted = true),
        NotificationSource("src_icici_imobile", SourceType.ANDROID_PACKAGE, "com.csam.icici.bank.imobile", "ICICI iMobile", isTrusted = true),
        NotificationSource("src_axis_mobile", SourceType.ANDROID_PACKAGE, "com.axis.mobile", "Axis Mobile", isTrusted = true)
    )

    val KNOWN_SMS_SENDERS = listOf(
        NotificationSource("src_sms_hdfc", SourceType.SMS_SENDER, "HDFCBK", "HDFC Bank", isTrusted = true),
        NotificationSource("src_sms_sbi", SourceType.SMS_SENDER, "SBINBNK", "State Bank of India", isTrusted = true),
        NotificationSource("src_sms_sbi_inb", SourceType.SMS_SENDER, "SBIINB", "SBI InTouch", isTrusted = true),
        NotificationSource("src_sms_axis", SourceType.SMS_SENDER, "AXISBK", "Axis Bank", isTrusted = true),
        NotificationSource("src_sms_icici", SourceType.SMS_SENDER, "ICICIB", "ICICI Bank", isTrusted = true),
        NotificationSource("src_sms_kotak", SourceType.SMS_SENDER, "KOTAKB", "Kotak Mahindra Bank", isTrusted = true),
        NotificationSource("src_sms_pnb", SourceType.SMS_SENDER, "PNBSMS", "Punjab National Bank", isTrusted = true),
        NotificationSource("src_sms_bob", SourceType.SMS_SENDER, "BOBTXN", "Bank of Baroda", isTrusted = true),
        NotificationSource("src_sms_bobsms", SourceType.SMS_SENDER, "BOBSMS", "Bank of Baroda", isTrusted = true),
        NotificationSource("src_sms_bob_baroda", SourceType.SMS_SENDER, "BARODA", "Bank of Baroda", isTrusted = true),
        NotificationSource("src_sms_bob_bank", SourceType.SMS_SENDER, "BOBBANK", "Bank of Baroda", isTrusted = true),
        NotificationSource("src_sms_idfc", SourceType.SMS_SENDER, "IDFCFB", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_idfcbk", SourceType.SMS_SENDER, "IDFCBK", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_idfc_short", SourceType.SMS_SENDER, "IDFC", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_idfcfirst", SourceType.SMS_SENDER, "IDFCFIRST", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_idfcfirstb", SourceType.SMS_SENDER, "IDFCFIRSTB", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_idfcsms", SourceType.SMS_SENDER, "IDFCSMS", "IDFC FIRST Bank", isTrusted = true),
        NotificationSource("src_sms_indus", SourceType.SMS_SENDER, "INDBNK", "IndusInd Bank", isTrusted = true),
        NotificationSource("src_sms_canara", SourceType.SMS_SENDER, "CANBNK", "Canara Bank", isTrusted = true),
        NotificationSource("src_sms_union", SourceType.SMS_SENDER, "UNIONB", "Union Bank of India", isTrusted = true),
        NotificationSource("src_sms_yes", SourceType.SMS_SENDER, "YESBNK", "Yes Bank", isTrusted = true),
        NotificationSource("src_sms_citi", SourceType.SMS_SENDER, "CITIBK", "Citi Bank", isTrusted = true),
        NotificationSource("src_sms_sc", SourceType.SMS_SENDER, "SCISMS", "Standard Chartered", isTrusted = true)
    )

    val SMS_PACKAGES = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.xiaomi.mms",
        "com.oneplus.mms"
    )
}
