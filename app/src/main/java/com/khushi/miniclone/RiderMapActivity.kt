class RiderMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var database: FirebaseDatabase
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var requestRideButton: Button
    private var riderLat: Double = 0.0
    private var riderLng: Double = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rider_map)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        database = FirebaseDatabase.getInstance()
        requestRideButton = findViewById(R.id.requestRideButton)

        // Initialize map
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Request Ride Click
        requestRideButton.setOnClickListener {
            if (riderLat != 0.0 && riderLng != 0.0) {
                requestRide()
            } else {
                Toast.makeText(this, "Getting your location, please wait...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.uiSettings.isZoomControlsEnabled = true

        // Get Current Location
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                101
            )
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                riderLat = location.latitude
                riderLng = location.longitude
                val riderLatLng = LatLng(riderLat, riderLng)
                mMap.addMarker(MarkerOptions().position(riderLatLng).title("You are here"))
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(riderLatLng, 15f))
            }
        }
    }

    private fun requestRide() {
        val currentUser = auth.currentUser ?: return
        val rideData = hashMapOf(
            "riderId" to currentUser.uid,
            "pickupLat" to riderLat,
            "pickupLng" to riderLng,
            "status" to "requested"
        )

        firestore.collection("rides")
            .add(rideData)
            .addOnSuccessListener {
                Toast.makeText(this, "Ride Requested!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to request ride", Toast.LENGTH_SHORT).show()
            }
    }
}
