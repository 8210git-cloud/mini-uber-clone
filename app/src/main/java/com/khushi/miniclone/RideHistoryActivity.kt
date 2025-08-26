class RideHistoryActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: RideAdapter
    private val rideList = ArrayList<Ride>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ride_history)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()
        recyclerView = findViewById(R.id.rideRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RideAdapter(rideList)
        recyclerView.adapter = adapter

        loadRides()
    }

    private fun loadRides() {
        val userId = auth.currentUser!!.uid
        firestore.collection("rides")
            .whereEqualTo("riderId", userId)
            .get()
            .addOnSuccessListener { snapshot ->
                rideList.clear()
                for (doc in snapshot.documents) {
                    val ride = doc.toObject(Ride::class.java)
                    if (ride != null) rideList.add(ride)
                }
                adapter.notifyDataSetChanged()
            }
    }
}
android:layout_alignParentBottom="true"
android:layout_centerHorizontal="true"
android:layout_marginBottom="25dp"/>