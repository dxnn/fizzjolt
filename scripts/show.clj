;; bb scripts/show.clj OUT-DIR [bucket ...]
;; Print undocumented divergences of the given buckets (default: the high
;; severity ones), shortest form first, one block each.
(require '[clojure.string :as str] '[clojure.edn :as edn])

(let [[dir & buckets] *command-line-args*
      want (if (seq buckets) (set (map keyword buckets)) #{:value :jolt-throws :jolt-hang :jolt-crash})
      ds (->> (str/split-lines (slurp (str dir "/divergences.edn")))
              (map #(edn/read-string {:default tagged-literal} %))
              (remove #(or (:rule %) (:known %)))
              (filter (comp want :bucket))
              (sort-by (comp count :form)))
      clip (fn [s n] (if (> (count s) n) (str (subs s 0 n) "…") s))]
  (doseq [d ds]
    (println (name (:bucket d)) "|" (:head d) "|" (clip (:form d) 260))
    (println "   jvm :" (clip (:jvm d) 200))
    (println "   jolt:" (clip (:jolt d) 200)))
  (println (count ds) "shown"))
