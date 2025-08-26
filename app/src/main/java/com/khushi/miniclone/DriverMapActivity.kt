class DriverMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var database: FirebaseDatabase
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var goOnlineButton: Button
    private lateinit var acceptRideButton: Button
    private var driverLat: Double = 0.0
    private var driverLng: Double = 0.0
    private var isOnline = false
    private var currentRideId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_map)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        database = FirebaseDatabase.getInstance()
        goOnlineButton = findViewById(R.id.goOnlineButton)
        acceptRideButton = findViewById(R.id.acceptRideButton)

        // Initialize map
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Go Online / Offline
        goOnlineButton.setOnClickListener {
            isOnline = !isOnline
            if (isOnline) {
                goOnlineButton.text = "Go Offline"
                startLocationUpdates()
            } else {
                goOnlineButton.text = "Go Online"
                stopLocationUpdates()
            }
        }

        // Accept Ride
        acceptRideButton.setOnClickListener {
            getNearestRide()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.uiSettings.isZoomControlsEnabled = true
    }

    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setMinUpdateIntervalMillis(3000)
            .build()

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                102
            )
            return
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                super.onLocationResult(result)
                val location = result.lastLocation ?: return
                driverLat = location.latitude
                driverLng = location.longitude

                val driverId = auth.currentUser!!.uid
                // Update driver location in Realtime DB
                database.getReference("driverLocations/$driverId").setValue(
                    mapOf("lat" to driverLat, "lng" to driverLng)
                )
            }
        }, Looper.getMainLooper())
    }

    private fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(object : LocationCallback() {})
        val driverId = auth.currentUser!!.uid
        // Remove from online drivers
        database.getReference("driverLocations/$driverId").removeValue()
    }

    private fun getNearestRide() {
        // Simple logic: get first ride with status "requested"
        firestore.collection("rides")
            .whereEqualTo("status", "requested")
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val ride = snapshot.documents[0]
                    currentRideId = ride.id
                    // Assign driver to ride
                    firestore.collection("rides").document(currentRideId!!)
                        .update(
                            mapOf(
                                "driverId" to auth.currentUser!!.uid,
                                "status" to "accepted"
                            )
                        ).addOnSuccessListener {
                            Toast.makeText(this, "Ride Accepted!", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    Toast.makeText(this, "No rides available", Toast.LENGTH_SHORT).show()
                }
            }
    }
}
t