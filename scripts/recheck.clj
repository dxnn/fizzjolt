;; bb -cp src scripts/recheck.clj OUT-DIR RUN-DIR...
;; Re-run every stored divergence that no documented rule explains on the jolt
;; binary in FUZZ_JOLT, compare against the stored JVM result, and write
;; OUT-DIR/still.edn (still diverging, reclassified) and a summary.
(require '[jolt-fuzz.exec :as exec] '[jolt-fuzz.compare :as cmp]
         '[babashka.fs :as fs] '[clojure.edn :as edn] '[clojure.string :as str])

(defn read-lines [f]
  (mapv #(edn/read-string {:default tagged-literal} %)
        (remove str/blank? (str/split-lines (slurp f)))))

(let [[out & runs] *command-line-args*
      ds (->> runs
              (mapcat #(read-lines (str % "/divergences.edn")))
              (remove :rule)
              (remove #(str/includes? (:form %) "\n"))
              (reduce (fn [m d] (if (m (:form d)) m (assoc m (:form d) d))) {})
              vals vec)
      work (str out "/work")
      _ (fs/create-dirs work)
      batch (str work "/batch.edn")
      _ (spit batch (str (str/join "\n" (map :form ds)) "\n"))
      jolt (exec/run-batch :jolt batch (count ds) work)
      still (keep-indexed
             (fn [i d]
               (when-let [c (cmp/classify (:form d) (:jvm d) (jolt i))]
                 (merge (dissoc d :rule :known :bucket :severity) c {:jolt (jolt i) :old-jolt (:jolt d)})))
             ds)]
  (spit (str out "/still.edn") (apply str (map #(str (pr-str %) "\n") still)))
  (println (count ds) "rechecked," (count still) "still diverge")
  (println "fixed by known id:"
           (pr-str (frequencies (map :known (remove (comp (set (map :form still)) :form) ds)))))
  (println "still, by [bucket known]:")
  (doseq [[k n] (sort-by (comp - val) (frequencies (map (juxt :bucket :known) still)))]
    (println " " n (pr-str k))))
