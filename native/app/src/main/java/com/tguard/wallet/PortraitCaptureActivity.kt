package com.tguard.wallet

import com.journeyapps.barcodescanner.CaptureActivity

/** The scanner library opens landscape by default; this subclass is declared portrait in the manifest. */
class PortraitCaptureActivity : CaptureActivity()
